package edu.neu.foodrescue;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

/**
 * Integration tests run against the real Docker MySQL with the seed data loaded.
 * If the database is not running they are SKIPPED (not failed), so the build stays green.
 * Every test removes the rows it creates.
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

    @BeforeAll
    static void requireDatabase() {
        assumeTrue(DBConnection.getInstance().testConnection(),
                "MySQL is not running - start it with: docker compose up -d");
    }

    @BeforeEach
    void loadSeedUsers() {
        staff = userDao.findByUsername("staff1");
        supplierManager = userDao.findByUsername("smanager");
        coordinator = userDao.findByUsername("coord1");
        charityManager = userDao.findByUsername("cmanager");
        assumeTrue(staff != null && supplierManager != null && coordinator != null && charityManager != null,
                "Seed users are missing - reset with: docker compose down -v && docker compose up -d");
    }

    @AfterEach
    void cleanUp() {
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
        f.setName("JUNIT " + name);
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
