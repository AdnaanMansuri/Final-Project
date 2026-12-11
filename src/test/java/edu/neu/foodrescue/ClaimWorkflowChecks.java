package edu.neu.foodrescue;

import static edu.neu.foodrescue.Check.assertEquals;
import static edu.neu.foodrescue.Check.assertNotNull;
import static edu.neu.foodrescue.Check.assertThrows;
import static edu.neu.foodrescue.Check.assertTrue;

import edu.neu.foodrescue.dao.OrganizationDao;
import edu.neu.foodrescue.model.FoodItem;
import edu.neu.foodrescue.model.FoodNeed;
import edu.neu.foodrescue.model.Organization;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.FoodCategory;
import edu.neu.foodrescue.model.enums.FoodStatus;
import edu.neu.foodrescue.model.enums.RequestStatus;
import edu.neu.foodrescue.model.enums.RequestType;
import edu.neu.foodrescue.model.enums.RoleType;
import edu.neu.foodrescue.model.workrequest.ClaimApprovalRequest;
import edu.neu.foodrescue.model.workrequest.FoodClaimRequest;
import edu.neu.foodrescue.model.workrequest.FoodNeedRequest;
import edu.neu.foodrescue.model.workrequest.WorkRequest;
import edu.neu.foodrescue.service.ClaimService;
import edu.neu.foodrescue.service.FoodNeedService;
import edu.neu.foodrescue.util.PasswordUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** WR2 -> WR3 -> pickup across both enterprises, competing claims, and WR4 food needs. */
public class ClaimWorkflowChecks extends DatabaseTestBase {

    private final ClaimService claims = new ClaimService();
    private final FoodNeedService needs = new FoodNeedService();

    public void competingClaimsAndPickup() {
        UserAccount shelterCoordinator = createShelterCoordinator();
        FoodItem f = postListing("bagels", FoodCategory.BAKERY, 20, "items", 5, true);
        int id = f.getId();

        assertThrows(IllegalStateException.class,
                () -> claims.requestClaim(coordinator, id, LocalDateTime.now().plusMinutes(2), ""), "too soon");
        assertThrows(IllegalStateException.class,
                () -> claims.requestClaim(coordinator, id, LocalDateTime.now().plusHours(6), ""), "after deadline");

        ClaimApprovalRequest wr2a = claims.requestClaim(coordinator, id, LocalDateTime.now().plusHours(1), "Dinner");
        ClaimApprovalRequest wr2b = claims.requestClaim(shelterCoordinator, id, LocalDateTime.now().plusHours(2), "");
        assertThrows(IllegalStateException.class,
                () -> claims.requestClaim(coordinator, id, LocalDateTime.now().plusHours(1), ""), "duplicate claim");

        FoodClaimRequest wr3a = claims.approveClaim(charityManager, requestDao.findById(wr2a.getId()), "OK");
        assertEquals("Dinner | OK", requestDao.findById(wr3a.getId()).getMessage(), "notes copied once into WR3");
        FoodClaimRequest wr3b = claims.approveClaim(charityManager, requestDao.findById(wr2b.getId()), "");
        assertTrue(wr3a.isInterEnterprise());
        assertEquals(2, requestDao.findInbox(supplierManager.getId(), supplierManager.getEnterpriseId(),
                RequestType.FOOD_CLAIM).stream().filter(r -> r.getId() == wr3a.getId() || r.getId() == wr3b.getId()).count(),
                "both WR3 reach the supplier enterprise");

        claims.acceptFoodClaim(supplierManager, requestDao.findById(wr3a.getId()), "See you at 6");
        assertEquals(FoodStatus.CLAIMED, foodDao.findById(id).getStatus());
        assertEquals(RequestStatus.REJECTED, requestDao.findById(wr3b.getId()).getStatus(), "competitor auto-rejected");

        listingService.markPickedUp(foodDao.findById(id));
        assertEquals(FoodStatus.PICKED_UP, foodDao.findById(id).getStatus());
        assertEquals(RequestStatus.COMPLETED, requestDao.findById(wr3a.getId()).getStatus());
    }

    public void claimOnFoodThatExpiredIsClosed() {
        FoodItem f = postListing("milk", FoodCategory.DAIRY, 6, "liters", 3, true);
        ClaimApprovalRequest wr2 = claims.requestClaim(coordinator, f.getId(), LocalDateTime.now().plusHours(1), "");
        foodDao.updateStatus(f.getId(), FoodStatus.EXPIRED);
        assertThrows(IllegalStateException.class,
                () -> claims.approveClaim(charityManager, requestDao.findById(wr2.getId()), ""));
        assertEquals(RequestStatus.REJECTED, requestDao.findById(wr2.getId()).getStatus());
    }

    public void foodNeedBroadcastRespondUpdateDelete() {
        FoodNeed need = new FoodNeed();
        need.setCategory(FoodCategory.PRODUCE);
        need.setQuantity(30);
        need.setDescription("CHECK vegetables for soup kitchen");
        need.setNeededBy(LocalDate.now().plusDays(2));
        assertTrue(needs.postNeed(coordinator, need) >= 1, "sent to at least one supplier enterprise");
        deleteNeedLater(need.getId());

        WorkRequest wr4 = requestDao.findInbox(supplierManager.getId(), supplierManager.getEnterpriseId(),
                RequestType.FOOD_NEED).stream()
                .filter(r -> need.getId() == ((FoodNeedRequest) r).getFoodNeedId()).findFirst().orElseThrow();
        assertTrue(wr4.isInterEnterprise());
        needs.respond(supplierManager, wr4, "We can give 20 kg tomorrow", true);
        assertTrue(needs.responseSummary(need.getId()).contains("1 can help"));

        need.setQuantity(25);
        needs.updateNeed(need);
        assertEquals(25, needDao.findById(need.getId()).getQuantity());

        needs.deleteNeed(need);
        assertTrue(requestDao.findByFoodNeed(need.getId()).isEmpty(), "WR4 removed with the need");
    }

    private UserAccount createShelterCoordinator() {
        Organization shelter = new OrganizationDao().findAll().stream()
                .filter(o -> o.getName().equals("Hope Shelter")).findFirst().orElseThrow();
        UserAccount u = new UserAccount();
        u.setUsername("check_coord2");
        u.setFullName("Check Shelter Coordinator");
        u.setRoleType(RoleType.CHARITY_COORDINATOR);
        u.setOrganizationId(shelter.getId());
        u.setPasswordHash(PasswordUtil.hash("secret1"));
        userDao.create(u);
        deleteUserLater(u.getId());
        UserAccount loaded = userDao.findById(u.getId());
        assertNotNull(loaded.getEnterpriseId());
        return loaded;
    }
}
