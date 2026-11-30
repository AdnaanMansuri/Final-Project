package edu.neu.foodrescue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.neu.foodrescue.model.Expirable;
import edu.neu.foodrescue.model.FoodItem;
import edu.neu.foodrescue.model.enums.FoodCategory;
import edu.neu.foodrescue.model.enums.FoodStatus;
import edu.neu.foodrescue.model.enums.RequestStatus;
import edu.neu.foodrescue.model.enums.RequestType;
import edu.neu.foodrescue.model.workrequest.FoodItemRequest;
import edu.neu.foodrescue.model.workrequest.WorkRequest;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** WR1: Store Staff posts, Supplier Manager approves / rejects, edits go back for approval. */
class ListingWorkflowTest extends DatabaseTestBase {

    @Test
    void postApproveEditRejectResubmit() {
        FoodItem f = postListing("croissants", FoodCategory.BAKERY, 12, "items", 1, false);
        assertEquals(FoodStatus.PENDING_APPROVAL, f.getStatus());
        assertEquals(Expirable.Urgency.RED, f.getUrgency(), "under 2 hours left is red");

        List<WorkRequest> inbox = requestDao.findInbox(supplierManager.getId(), supplierManager.getEnterpriseId(),
                RequestType.DONATION_LISTING);
        WorkRequest wr1 = inbox.stream()
                .filter(r -> f.getId() == ((FoodItemRequest) r).getFoodItemId()).findFirst().orElseThrow();
        assertEquals("12 items", ((FoodItemRequest) wr1).getFoodAmount());

        listingService.approveListing(supplierManager, wr1, "Looks good");
        assertEquals(FoodStatus.AVAILABLE, foodDao.findById(f.getId()).getStatus());
        assertTrue(foodDao.findAvailable().stream().anyMatch(x -> x.getId() == f.getId()),
                "approved item is visible to charities (also guards the time-zone bug)");
        assertThrows(IllegalStateException.class,
                () -> listingService.approveListing(supplierManager, requestDao.findById(wr1.getId()), ""),
                "a request cannot be approved twice");

        FoodItem edit = foodDao.findById(f.getId());
        edit.setQuantity(10);
        listingService.editListing(staff, edit);
        assertEquals(FoodStatus.PENDING_APPROVAL, foodDao.findById(f.getId()).getStatus(), "edit needs re-approval");

        WorkRequest second = requestDao.findByFoodItem(f.getId(), RequestType.DONATION_LISTING).stream()
                .filter(r -> r.getStatus() == RequestStatus.PENDING).findFirst().orElseThrow();
        listingService.rejectListing(supplierManager, second, "Please add allergens");
        assertEquals(FoodStatus.REJECTED, foodDao.findById(f.getId()).getStatus());

        FoodItem fix = foodDao.findById(f.getId());
        fix.setAllergens("gluten");
        listingService.editListing(staff, fix);
        assertEquals(3, requestDao.findByFoodItem(f.getId(), RequestType.DONATION_LISTING).size(), "resubmitted");
    }

    @Test
    void expiredListingCannotBeApproved() {
        FoodItem f = postListing("old soup", FoodCategory.PREPARED_MEAL, 3, "liters", 1, false);
        f.setPickupDeadline(LocalDateTime.now().minusMinutes(5));
        foodDao.update(f);
        WorkRequest wr1 = requestDao.findByFoodItem(f.getId(), RequestType.DONATION_LISTING).get(0);
        assertThrows(IllegalStateException.class, () -> listingService.approveListing(supplierManager, wr1, ""));
        assertEquals(FoodStatus.EXPIRED, foodDao.findById(f.getId()).getStatus());
    }

    @Test
    void claimedItemsAreLocked() {
        FoodItem f = postListing("locked bread", FoodCategory.BAKERY, 5, "loaves", 4, true);
        foodDao.updateStatus(f.getId(), FoodStatus.CLAIMED);
        FoodItem claimed = foodDao.findById(f.getId());
        assertFalse(edu.neu.foodrescue.service.FoodListingService.isEditable(claimed));
        assertThrows(IllegalStateException.class, () -> listingService.deleteListing(claimed));
    }
}
