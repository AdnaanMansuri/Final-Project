package edu.neu.foodrescue.ui.common;

import edu.neu.foodrescue.model.workrequest.ClaimApprovalRequest;
import edu.neu.foodrescue.model.workrequest.DonationListingRequest;
import edu.neu.foodrescue.model.workrequest.FoodClaimRequest;
import edu.neu.foodrescue.model.workrequest.FoodNeedRequest;
import edu.neu.foodrescue.model.workrequest.WorkRequest;
import edu.neu.foodrescue.util.Formats;

/** The "details" column text for each work request type, shared by every inbox and tracking view. */
public final class RequestDetails {

    private RequestDetails() { }

    public static String of(WorkRequest r) {
        if (r instanceof DonationListingRequest d) {
            return d.getFoodAmount() + " from " + d.getSupplierOrgName()
                    + ", pickup by " + Formats.dateTime(d.getFoodDeadline());
        }
        if (r instanceof ClaimApprovalRequest c) {
            return c.getFoodAmount() + " from " + c.getSupplierOrgName()
                    + " for " + c.getCharityOrgName() + ", pickup " + Formats.dateTime(c.getPickupTime());
        }
        if (r instanceof FoodClaimRequest c) {
            return c.getFoodAmount() + " from " + c.getSupplierOrgName()
                    + ", pickup " + Formats.dateTime(c.getPickupTime());
        }
        if (r instanceof FoodNeedRequest n) {
            return "Needed by " + Formats.date(n.getNeededBy())
                    + (n.getNeedDescription() == null ? "" : ": " + n.getNeedDescription());
        }
        return "";
    }
}
