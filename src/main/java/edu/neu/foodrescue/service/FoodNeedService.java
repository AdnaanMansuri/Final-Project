package edu.neu.foodrescue.service;

import edu.neu.foodrescue.dao.EnterpriseDao;
import edu.neu.foodrescue.dao.FoodNeedDao;
import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.Enterprise;
import edu.neu.foodrescue.model.FoodNeed;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.EnterpriseType;
import edu.neu.foodrescue.model.workrequest.FoodNeedRequest;
import edu.neu.foodrescue.model.workrequest.WorkRequest;
import java.util.List;

/** WR4: a charity posts what it needs and every supplier enterprise receives a Food Need request. */
public class FoodNeedService {

    private final FoodNeedDao needDao = new FoodNeedDao();
    private final WorkRequestDao requestDao = new WorkRequestDao();
    private final EnterpriseDao enterpriseDao = new EnterpriseDao();

    /** Saves the need and broadcasts one WR4 per supplier enterprise. Returns how many were sent. */
    public int postNeed(UserAccount coordinator, FoodNeed need) {
        List<Enterprise> suppliers = enterpriseDao.findByType(EnterpriseType.SUPPLIER);
        if (suppliers.isEmpty()) {
            throw new IllegalStateException("There are no supplier enterprises in the network yet.");
        }
        need.setCharityOrgId(coordinator.getOrganizationId());
        needDao.create(need);
        for (Enterprise supplier : suppliers) {
            FoodNeedRequest r = new FoodNeedRequest();
            r.setSenderId(coordinator.getId());
            r.setTargetEnterpriseId(supplier.getId());
            r.setFoodNeedId(need.getId());
            r.setCharityOrgId(coordinator.getOrganizationId());
            r.setMessage(need.getDescription());
            requestDao.create(r);
        }
        return suppliers.size();
    }

    public void updateNeed(FoodNeed need) {
        needDao.update(need);
    }

    /** Deleting the need also removes its WR4 requests (ON DELETE CASCADE). */
    public void deleteNeed(FoodNeed need) {
        needDao.delete(need.getId());
    }

    /** Supplier Manager says "we can help" (accept) or "we cannot" (reject). */
    public void respond(UserAccount supplierManager, WorkRequest request, String note, boolean accept) {
        if (!(request instanceof FoodNeedRequest)) {
            throw new IllegalStateException("This is not a food need request.");
        }
        if (accept) {
            request.approve(note);
        } else {
            request.reject(note);
        }
        request.setReceiverId(supplierManager.getId());
        requestDao.update(request);
    }

    /** "1 accepted, 2 pending" summary of the responses to one need. */
    public String responseSummary(int needId) {
        int accepted = 0;
        int pending = 0;
        int declined = 0;
        for (WorkRequest r : requestDao.findByFoodNeed(needId)) {
            switch (r.getStatus()) {
                case ACCEPTED, COMPLETED -> accepted++;
                case PENDING -> pending++;
                default -> declined++;
            }
        }
        StringBuilder sb = new StringBuilder();
        if (accepted > 0) {
            sb.append(accepted).append(" can help");
        }
        if (pending > 0) {
            sb.append(sb.length() > 0 ? ", " : "").append(pending).append(" waiting");
        }
        if (declined > 0) {
            sb.append(sb.length() > 0 ? ", " : "").append(declined).append(" declined/expired");
        }
        return sb.length() == 0 ? "-" : sb.toString();
    }
}
