package edu.neu.foodrescue.ui.charity;

import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.RequestType;
import edu.neu.foodrescue.model.enums.RoleType;
import edu.neu.foodrescue.service.ClaimService;
import edu.neu.foodrescue.ui.MainFrame;
import edu.neu.foodrescue.ui.admin.UserAccountPanel;
import edu.neu.foodrescue.ui.common.RequestDetails;
import edu.neu.foodrescue.ui.common.RequestInboxPanel;
import edu.neu.foodrescue.ui.common.WorkAreaPanel;
import java.util.List;

public class CharityManagerWorkArea extends WorkAreaPanel {

    public CharityManagerWorkArea(MainFrame frame, UserAccount user) {
        super(frame, user, "Charity Manager");
        WorkRequestDao requestDao = new WorkRequestDao();
        ClaimService claimService = new ClaimService();

        // WR2: Coordinator -> Charity Manager (intra-enterprise). Approving sends WR3 to the supplier.
        addTab("Claim Approvals", new RequestInboxPanel(
                "Claims from your coordinators (WR2)", "Food and pickup", "Approve & send to supplier",
                () -> requestDao.findInbox(user.getId(), user.getEnterpriseId(), RequestType.CLAIM_APPROVAL),
                RequestDetails::of,
                (r, note) -> claimService.approveClaim(user, r, note),
                (r, note) -> claimService.rejectClaim(user, r, note)));

        addTab("Impact Dashboard", new ImpactDashboardPanel(user));

        addTab("Request Tracking", RequestInboxPanel.readOnly(
                "All requests of " + user.getEnterpriseName(), "Details",
                () -> requestDao.findByCharityEnterprise(user.getEnterpriseId()),
                RequestDetails::of));

        addTab("Coordinator Accounts", new UserAccountPanel("Coordinators in " + user.getEnterpriseName(), user,
                List.of(RoleType.CHARITY_COORDINATOR), user.getEnterpriseId()));
    }
}
