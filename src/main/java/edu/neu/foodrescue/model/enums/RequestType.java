package edu.neu.foodrescue.model.enums;

public enum RequestType {
    DONATION_LISTING("WR1", "Donation Listing"),
    CLAIM_APPROVAL("WR2", "Claim Approval"),
    FOOD_CLAIM("WR3", "Food Claim"),
    FOOD_NEED("WR4", "Food Need");

    private final String code;
    private final String label;

    RequestType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** Short id used in the docs and diagrams, e.g. "WR3". */
    public String getCode() { return code; }

    @Override
    public String toString() { return code + " " + label; }
}
