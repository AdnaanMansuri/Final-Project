package edu.neu.foodrescue.service;

import edu.neu.foodrescue.dao.FoodItemDao;
import edu.neu.foodrescue.dao.OrganizationDao;
import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.FoodItem;
import edu.neu.foodrescue.model.Organization;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.FoodStatus;
import edu.neu.foodrescue.model.enums.RequestStatus;
import edu.neu.foodrescue.model.workrequest.ClaimApprovalRequest;
import edu.neu.foodrescue.model.workrequest.FoodClaimRequest;
import edu.neu.foodrescue.model.workrequest.FoodItemRequest;
import edu.neu.foodrescue.model.workrequest.WorkRequest;
import edu.neu.foodrescue.util.DataAccessException;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Claim workflow across both enterprises:
 *   Coordinator --WR2--> Charity Manager --WR3--> Supplier enterprise --> Store Staff pickup.
 * Rule violations throw IllegalStateException with a message meant for the user.
 */
public class ClaimService {

    /** Coordinators must leave the store at least this long to prepare. */
    public static final int MIN_PICKUP_LEAD_MINUTES = 10;

    private final FoodItemDao foodDao = new FoodItemDao();
    private final WorkRequestDao requestDao = new WorkRequestDao();
    private final OrganizationDao organizationDao = new OrganizationDao();

    /** WR2: Coordinator asks their Charity Manager to approve claiming an available item. */
    public ClaimApprovalRequest requestClaim(UserAccount coordinator, int foodItemId, LocalDateTime pickupTime, String note) {
        FoodItem item = requireClaimable(foodItemId);
        validatePickupTime(item, pickupTime);
        if (hasOpenClaim(item.getId(), coordinator.getOrganizationId())) {
            throw new IllegalStateException("Your organization already has an open claim for \"" + item.getName() + "\".");
        }
        ClaimApprovalRequest r = new ClaimApprovalRequest();
        r.setSenderId(coordinator.getId());
        r.setTargetEnterpriseId(coordinator.getEnterpriseId());
        r.setFoodItemId(item.getId());
        r.setCharityOrgId(coordinator.getOrganizationId());
        r.setPickupTime(pickupTime);
        r.setMessage(note == null || note.isBlank() ? null : note.trim());
        requestDao.create(r);
        return r;
    }

    /** Charity Manager approves WR2: WR3 is sent to the supplier's enterprise. */
    public FoodClaimRequest approveClaim(UserAccount charityManager, WorkRequest request, String note) {
        ClaimApprovalRequest wr2 = asClaimApproval(request);
        FoodItem item = foodDao.findById(wr2.getFoodItemId());
        if (item == null || item.getStatus() != FoodStatus.AVAILABLE || item.isExpired()) {
            closeAsUnavailable(wr2, charityManager);
            throw new IllegalStateException("This food is no longer available, so the claim was closed.");
        }
        validatePickupTime(item, wr2.getPickupTime());

        String coordinatorNote = wr2.getMessage(); // read before approve() appends the manager's note
        wr2.approve(note);
        wr2.setReceiverId(charityManager.getId());
        requestDao.update(wr2);

        Organization supplier = organizationDao.findById(item.getSupplierOrgId());
        FoodClaimRequest wr3 = new FoodClaimRequest();
        wr3.setSenderId(charityManager.getId());
        wr3.setTargetEnterpriseId(supplier.getEnterpriseId());
        wr3.setFoodItemId(item.getId());
        wr3.setCharityOrgId(wr2.getCharityOrgId());
        wr3.setPickupTime(wr2.getPickupTime());
        wr3.setMessage(joinNotes(coordinatorNote, note));
        try {
            requestDao.create(wr3);
        } catch (DataAccessException e) {
            // undo WR2 approval so the manager can retry
            wr2.setStatus(RequestStatus.PENDING);
            wr2.setResolveDate(null);
            requestDao.update(wr2);
            throw e;
        }
        return wr3;
    }

    public void rejectClaim(UserAccount charityManager, WorkRequest request, String reason) {
        ClaimApprovalRequest wr2 = asClaimApproval(request);
        wr2.reject(reason);
        wr2.setReceiverId(charityManager.getId());
        requestDao.update(wr2);
    }

    /**
     * Supplier Manager accepts WR3: the item is reserved (CLAIMED) for this charity and every
     * other open claim on the same item is closed automatically.
     */
    public void acceptFoodClaim(UserAccount supplierManager, WorkRequest request, String note) {
        FoodClaimRequest wr3 = asFoodClaim(request);
        FoodItem item = foodDao.findById(wr3.getFoodItemId());
        if (item == null || item.getStatus() != FoodStatus.AVAILABLE || item.isExpired()) {
            closeAsUnavailable(wr3, supplierManager);
            throw new IllegalStateException("This food is no longer available, so the claim was closed.");
        }
        if (wr3.getPickupTime() != null && wr3.getPickupTime().isBefore(LocalDateTime.now())) {
            wr3.reject("Pickup time has passed. Please claim again with a new time.");
            wr3.setReceiverId(supplierManager.getId());
            requestDao.update(wr3);
            throw new IllegalStateException("The requested pickup time has already passed, so the claim was rejected.");
        }
        wr3.approve(note);
        wr3.setReceiverId(supplierManager.getId());
        requestDao.update(wr3);
        foodDao.updateStatus(item.getId(), FoodStatus.CLAIMED);

        for (WorkRequest other : requestDao.findOpenByFoodItem(item.getId())) {
            boolean isClaim = other instanceof ClaimApprovalRequest || other instanceof FoodClaimRequest;
            if (isClaim && other.getId() != wr3.getId() && other.getStatus() == RequestStatus.PENDING) {
                other.reject("Food was claimed by another charity.");
                requestDao.update(other);
            }
        }
    }

    public void rejectFoodClaim(UserAccount supplierManager, WorkRequest request, String reason) {
        FoodClaimRequest wr3 = asFoodClaim(request);
        wr3.reject(reason);
        wr3.setReceiverId(supplierManager.getId());
        requestDao.update(wr3);
    }

    // ---------- rules ----------

    /** True if this charity org already has a pending/accepted WR2 or WR3 for the item. */
    public boolean hasOpenClaim(int foodItemId, Integer charityOrgId) {
        for (WorkRequest r : requestDao.findOpenByFoodItem(foodItemId)) {
            Integer org = r instanceof ClaimApprovalRequest ca ? ca.getCharityOrgId()
                    : r instanceof FoodClaimRequest fc ? fc.getCharityOrgId() : null;
            if (org != null && Objects.equals(org, charityOrgId)) {
                return true;
            }
        }
        return false;
    }

    public static void validatePickupTime(FoodItem item, LocalDateTime pickupTime) {
        if (pickupTime == null) {
            throw new IllegalStateException("Please choose a pickup time.");
        }
        if (pickupTime.isBefore(LocalDateTime.now().plusMinutes(MIN_PICKUP_LEAD_MINUTES))) {
            throw new IllegalStateException("Pickup time must be at least " + MIN_PICKUP_LEAD_MINUTES + " minutes from now.");
        }
        if (pickupTime.isAfter(item.getPickupDeadline())) {
            throw new IllegalStateException("Pickup time must be before the store's deadline ("
                    + edu.neu.foodrescue.util.Formats.dateTime(item.getPickupDeadline()) + ").");
        }
    }

    private FoodItem requireClaimable(int foodItemId) {
        FoodItem item = foodDao.findById(foodItemId);
        if (item == null) {
            throw new IllegalStateException("This listing no longer exists.");
        }
        if (item.getStatus() != FoodStatus.AVAILABLE || item.isExpired()) {
            throw new IllegalStateException("\"" + item.getName() + "\" is no longer available.");
        }
        return item;
    }

    private void closeAsUnavailable(FoodItemRequest r, UserAccount actor) {
        if (r.getStatus() == RequestStatus.PENDING) {
            r.reject("Food no longer available.");
            r.setReceiverId(actor.getId());
            requestDao.update(r);
        }
    }

    private static ClaimApprovalRequest asClaimApproval(WorkRequest r) {
        if (r instanceof ClaimApprovalRequest ca && ca.getFoodItemId() != null) {
            return ca;
        }
        throw new IllegalStateException("This is not a claim approval request.");
    }

    private static FoodClaimRequest asFoodClaim(WorkRequest r) {
        if (r instanceof FoodClaimRequest fc && fc.getFoodItemId() != null) {
            return fc;
        }
        throw new IllegalStateException("This is not a food claim request.");
    }

    private static String joinNotes(String a, String b) {
        boolean hasA = a != null && !a.isBlank();
        boolean hasB = b != null && !b.isBlank();
        if (hasA && hasB) {
            return a.trim() + " | " + b.trim();
        }
        return hasA ? a.trim() : hasB ? b.trim() : null;
    }
}
