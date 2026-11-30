package edu.neu.foodrescue.ui.supplier;

import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.RequestType;
import edu.neu.foodrescue.model.enums.RoleType;
import edu.neu.foodrescue.service.ClaimService;
import edu.neu.foodrescue.service.FoodListingService;
import edu.neu.foodrescue.service.FoodNeedService;
import edu.neu.foodrescue.ui.MainFrame;
import edu.neu.foodrescue.ui.admin.UserAccountPanel;
import edu.neu.foodrescue.ui.common.RequestDetails;
import edu.neu.foodrescue.ui.common.RequestInboxPanel;
import edu.neu.foodrescue.ui.common.WorkAreaPanel;
import java.util.List;

public class SupplierManagerWorkArea extends WorkAreaPanel {

    public SupplierManagerWorkArea(MainFrame frame, UserAccount user) {
        super(frame, user, "Supplier Manager");
        WorkRequestDao requestDao = new WorkRequestDao();
        FoodListingService listingService = new FoodListingService();
        ClaimService claimService = new ClaimService();
        FoodNeedService needService = new FoodNeedService();

        // WR1: Store Staff -> Supplier Manager (intra-enterprise)
        addTab("Listing Approvals", new RequestInboxPanel(
                "Donation listings waiting for approval (WR1)", "Food details", "Approve",
                () -> requestDao.findInbox(user.getId(), user.getEnterpriseId(), RequestType.DONATION_LISTING),
                RequestDetails::of,
                (r, note) -> listingService.approveListing(user, r, note),
                (r, note) -> listingService.rejectListing(user, r, note)));

        // WR3: Charity enterprise -> Supplier enterprise (inter-enterprise)
        addTab("Food Claims", new RequestInboxPanel(
                "Claims from charities (WR3)", "Food and pickup", "Accept claim",
                () -> requestDao.findInbox(user.getId(), user.getEnterpriseId(), RequestType.FOOD_CLAIM),
                RequestDetails::of,
                (r, note) -> claimService.acceptFoodClaim(user, r, note),
                (r, note) -> claimService.rejectFoodClaim(user, r, note)));

        // WR4: Charity -> Supplier enterprise (inter-enterprise)
        addTab("Food Needs", new RequestInboxPanel(
                "What charities need (WR4)", "Needed by / description", "We can help",
                () -> requestDao.findInbox(user.getId(), user.getEnterpriseId(), RequestType.FOOD_NEED),
                RequestDetails::of,
                (r, note) -> needService.respond(user, r, note, true),
                (r, note) -> needService.respond(user, r, note, false)));

        addTab("Staff Accounts", new UserAccountPanel("Store Staff in " + user.getEnterpriseName(), user,
                List.of(RoleType.STORE_STAFF), user.getEnterpriseId()));
    }
}
