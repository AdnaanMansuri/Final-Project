package edu.neu.foodrescue.model.workrequest;

import edu.neu.foodrescue.model.enums.RequestType;
import java.time.LocalDate;

/** WR4 (inter-enterprise): Charity broadcasts a food need to a Supplier enterprise. */
public class FoodNeedRequest extends WorkRequest {

    private Integer foodNeedId;
    private String foodNeedSummary;
    private String needDescription;
    private LocalDate neededBy;
    private Integer charityOrgId;
    private String charityOrgName;

    @Override
    public RequestType getType() { return RequestType.FOOD_NEED; }

    @Override
    public boolean isInterEnterprise() { return true; }

    @Override
    public String getSummary() {
        return (charityOrgName == null ? "Charity" : charityOrgName) + " needs " + foodNeedSummary;
    }

    public Integer getFoodNeedId() { return foodNeedId; }
    public void setFoodNeedId(Integer foodNeedId) { this.foodNeedId = foodNeedId; }
    public String getFoodNeedSummary() { return foodNeedSummary; }
    public void setFoodNeedSummary(String foodNeedSummary) { this.foodNeedSummary = foodNeedSummary; }
    public String getNeedDescription() { return needDescription; }
    public void setNeedDescription(String needDescription) { this.needDescription = needDescription; }
    public LocalDate getNeededBy() { return neededBy; }
    public void setNeededBy(LocalDate neededBy) { this.neededBy = neededBy; }
    public Integer getCharityOrgId() { return charityOrgId; }
    public void setCharityOrgId(Integer charityOrgId) { this.charityOrgId = charityOrgId; }
    public String getCharityOrgName() { return charityOrgName; }
    public void setCharityOrgName(String charityOrgName) { this.charityOrgName = charityOrgName; }
}
