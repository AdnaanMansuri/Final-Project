package edu.neu.foodrescue;

import edu.neu.foodrescue.dao.FoodItemDao;
import edu.neu.foodrescue.dao.FoodNeedDao;
import edu.neu.foodrescue.dao.UserAccountDao;
import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.FoodItem;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.FoodCategory;
import edu.neu.foodrescue.model.enums.RequestType;
import edu.neu.foodrescue.service.FoodListingService;
import edu.neu.foodrescue.util.DBConnection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Base class for the plain-Java integration checks (no test framework).
 * They run against the real Docker MySQL with the seed data loaded;
 * RunAllChecks skips them if the database is not running. Every check removes the rows it creates.
 */
public abstract class DatabaseTestBase {

    protected final UserAccountDao userDao = new UserAccountDao();
    protected final FoodItemDao foodDao = new FoodItemDao();
    protected final FoodNeedDao needDao = new FoodNeedDao();
    protected final WorkRequestDao requestDao = new WorkRequestDao();
    protected final FoodListingService listingService = new FoodListingService();

    protected UserAccount staff;
    protected UserAccount supplierManager;
    protected UserAccount coordinator;
    protected UserAccount charityManager;

    private final List<Integer> foodToDelete = new ArrayList<>();
    private final List<Integer> needsToDelete = new ArrayList<>();
    private final List<Integer> usersToDelete = new ArrayList<>();

    public static boolean databaseAvailable() {
        return DBConnection.getInstance().testConnection();
    }

    /** Loads the seed users; returns false if they are missing (database not seeded). */
    public boolean loadSeedUsers() {
        staff = userDao.findByUsername("staff1");
        supplierManager = userDao.findByUsername("smanager");
        coordinator = userDao.findByUsername("coord1");
        charityManager = userDao.findByUsername("cmanager");
        return staff != null && supplierManager != null && coordinator != null && charityManager != null;
    }

    public void cleanUp() {
        foodToDelete.forEach(foodDao::delete);       // cascades to their work requests
        needsToDelete.forEach(needDao::delete);
        usersToDelete.forEach(userDao::delete);
    }

    protected void deleteFoodLater(int id) { foodToDelete.add(id); }
    protected void deleteNeedLater(int id) { needsToDelete.add(id); }
    protected void deleteUserLater(int id) { usersToDelete.add(id); }

    /** Posts a listing as Store Staff and (optionally) approves it as Supplier Manager. */
    protected FoodItem postListing(String name, FoodCategory category, double qty, String unit,
                                   int hoursUntilDeadline, boolean approve) {
        FoodItem f = new FoodItem();
        f.setName("CHECK " + name);
        f.setCategory(category);
        f.setQuantity(qty);
        f.setUnit(unit);
        f.setPickupDeadline(LocalDateTime.now().plusHours(hoursUntilDeadline).withSecond(0).withNano(0));
        listingService.postListing(staff, f);
        deleteFoodLater(f.getId());
        if (approve) {
            listingService.approveListing(supplierManager,
                    requestDao.findByFoodItem(f.getId(), RequestType.DONATION_LISTING).get(0), "");
        }
        return foodDao.findById(f.getId());
    }
}
