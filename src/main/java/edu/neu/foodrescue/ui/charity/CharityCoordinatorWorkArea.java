package edu.neu.foodrescue.ui.charity;

import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.ui.MainFrame;
import edu.neu.foodrescue.ui.common.RequestDetails;
import edu.neu.foodrescue.ui.common.RequestInboxPanel;
import edu.neu.foodrescue.ui.common.WorkAreaPanel;

public class CharityCoordinatorWorkArea extends WorkAreaPanel {

    public CharityCoordinatorWorkArea(MainFrame frame, UserAccount user) {
        super(frame, user, "Charity Coordinator");
        WorkRequestDao requestDao = new WorkRequestDao();

        addTab("Available Food", new AvailableFoodPanel(user));
        addTab("Food Needs", new FoodNeedsPanel(user));
        // Follow every request for this organization: WR2 -> WR3 -> pickup, and WR4 responses
        addTab("My Requests", RequestInboxPanel.readOnly(
                "Requests for " + user.getOrganizationName(), "Details",
                () -> requestDao.findByCharityOrg(user.getOrganizationId()),
                RequestDetails::of));
    }
}
