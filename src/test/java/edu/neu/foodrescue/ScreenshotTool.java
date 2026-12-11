package edu.neu.foodrescue;

import edu.neu.foodrescue.dao.FoodItemDao;
import edu.neu.foodrescue.dao.FoodNeedDao;
import edu.neu.foodrescue.dao.UserAccountDao;
import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.FoodItem;
import edu.neu.foodrescue.model.FoodNeed;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.FoodCategory;
import edu.neu.foodrescue.model.enums.RequestType;
import edu.neu.foodrescue.model.workrequest.ClaimApprovalRequest;
import edu.neu.foodrescue.model.workrequest.FoodClaimRequest;
import edu.neu.foodrescue.service.AuthService;
import edu.neu.foodrescue.service.ClaimService;
import edu.neu.foodrescue.service.FoodListingService;
import edu.neu.foodrescue.service.FoodNeedService;
import edu.neu.foodrescue.ui.MainFrame;
import edu.neu.foodrescue.ui.common.UIStyle;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

/**
 * Generates a PNG of every screen of the running application (plain Java + Swing, no libraries).
 * It loads a realistic demo scenario through the real services, renders the login screen and
 * every tab of every role, then deletes the demo data again.
 *
 * Usage (MySQL must be running):  RunFile this class, optional argument = output folder
 * (default docs/screenshots/app).
 */
public final class ScreenshotTool {

    private static final int WIDTH = 1280;
    private static final int HEIGHT = 760;

    private final List<Integer> createdFood = new ArrayList<>();
    private final List<Integer> createdNeeds = new ArrayList<>();
    private final WorkRequestDao requestDao = new WorkRequestDao();
    private final FoodListingService listing = new FoodListingService();
    private final ClaimService claims = new ClaimService();
    private int counter = 0;

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "docs/screenshots/app");
        if (!out.isDirectory() && !out.mkdirs()) {
            throw new IllegalStateException("Cannot create " + out.getAbsolutePath());
        }
        if (!DatabaseTestBase.databaseAvailable()) {
            System.out.println("MySQL is not running. Start it with: docker compose up -d");
            return;
        }
        new ScreenshotTool().run(out);
        System.exit(0);
    }

    private void run(File out) throws Exception {
        UserAccountDao users = new UserAccountDao();
        UserAccount staff = users.findByUsername("staff1");
        UserAccount smgr = users.findByUsername("smanager");
        UserAccount coord = users.findByUsername("coord1");
        UserAccount cmgr = users.findByUsername("cmanager");
        try {
            seedScenario(staff, smgr, coord, cmgr);
            SwingUtilities.invokeAndWait(() -> {
                UIStyle.installLookAndFeel();
                renderLogin(out);
            });
            for (String username : new String[]{"admin", "smanager", "staff1", "cmanager", "coord1"}) {
                UserAccount u = new AuthService().login(username, "password123".toCharArray());
                SwingUtilities.invokeAndWait(() -> renderAllTabs(u, out));
            }
        } finally {
            createdFood.forEach(new FoodItemDao()::delete);
            createdNeeds.forEach(new FoodNeedDao()::delete);
            System.out.println("Demo data removed. Screenshots in " + out.getAbsolutePath());
        }
    }

    /** A believable afternoon: finished rescues, one waiting pickup, open claims, fresh listings, a need. */
    private void seedScenario(UserAccount staff, UserAccount smgr, UserAccount coord, UserAccount cmgr) {
        rescue(staff, smgr, coord, cmgr, "Sourdough loaves", FoodCategory.BAKERY, 24, "loaves", "gluten");
        rescue(staff, smgr, coord, cmgr, "Apples", FoodCategory.PRODUCE, 15, "kg", null);
        rescue(staff, smgr, coord, cmgr, "Greek yogurt cups", FoodCategory.DAIRY, 8, "items", "dairy");

        int bagels = post(staff, smgr, "Bagels", FoodCategory.BAKERY, 30, "items", "gluten, sesame", 5, true);
        ClaimApprovalRequest a = claims.requestClaim(coord, bagels, LocalDateTime.now().plusHours(2), "Breakfast program");
        FoodClaimRequest c = claims.approveClaim(cmgr, requestDao.findById(a.getId()), "Approved");
        claims.acceptFoodClaim(smgr, requestDao.findById(c.getId()), "Ask for Lee at the counter");

        int wraps = post(staff, smgr, "Veggie wraps", FoodCategory.PREPARED_MEAL, 12, "items", null, 3, true);
        claims.requestClaim(coord, wraps, LocalDateTime.now().plusHours(1), "For tonight's shelter dinner");

        int soup = post(staff, smgr, "Tomato soup", FoodCategory.PREPARED_MEAL, 6, "liters", "celery", 4, true);
        ClaimApprovalRequest s = claims.requestClaim(coord, soup, LocalDateTime.now().plusHours(2), "Soup kitchen");
        claims.approveClaim(cmgr, requestDao.findById(s.getId()), "OK");

        post(staff, smgr, "Milk cartons", FoodCategory.DAIRY, 10, "liters", "dairy", 1, true);
        post(staff, smgr, "Croissants", FoodCategory.BAKERY, 18, "items", "gluten, dairy", 20, false);
        post(staff, smgr, "Mixed salad boxes", FoodCategory.PRODUCE, 9, "boxes", null, 8, false);

        FoodNeed need = new FoodNeed();
        need.setCategory(FoodCategory.PRODUCE);
        need.setQuantity(40);
        need.setDescription("Vegetables for Friday soup kitchen");
        need.setNeededBy(LocalDate.now().plusDays(3));
        new FoodNeedService().postNeed(coord, need);
        createdNeeds.add(need.getId());
    }

    private int post(UserAccount staff, UserAccount smgr, String name, FoodCategory cat, double qty, String unit,
                     String allergens, int hours, boolean approve) {
        FoodItem f = new FoodItem();
        f.setName(name);
        f.setCategory(cat);
        f.setQuantity(qty);
        f.setUnit(unit);
        f.setAllergens(allergens);
        f.setPickupDeadline(LocalDateTime.now().plusHours(hours).withSecond(0).withNano(0));
        listing.postListing(staff, f);
        createdFood.add(f.getId());
        if (approve) {
            listing.approveListing(smgr, requestDao.findByFoodItem(f.getId(), RequestType.DONATION_LISTING).get(0), "");
        }
        return f.getId();
    }

    private void rescue(UserAccount staff, UserAccount smgr, UserAccount coord, UserAccount cmgr,
                        String name, FoodCategory cat, double qty, String unit, String allergens) {
        int id = post(staff, smgr, name, cat, qty, unit, allergens, 6, true);
        ClaimApprovalRequest a = claims.requestClaim(coord, id, LocalDateTime.now().plusHours(1), "");
        FoodClaimRequest c = claims.approveClaim(cmgr, requestDao.findById(a.getId()), "");
        claims.acceptFoodClaim(smgr, requestDao.findById(c.getId()), "");
        listing.markPickedUp(new FoodItemDao().findById(id));
    }

    // ---------- rendering ----------

    private void renderLogin(File out) {
        MainFrame frame = new MainFrame();
        frame.setSize(WIDTH, HEIGHT);
        frame.setVisible(true);
        frame.validate();
        save(frame.getContentPane(), new File(out, String.format("%02d-login.png", ++counter)));
        frame.dispose();
    }

    private void renderAllTabs(UserAccount user, File out) {
        JFrame frame = new JFrame();
        JPanel area = user.getRole().createWorkArea(null, user);
        frame.setContentPane(area);
        frame.setSize(WIDTH, HEIGHT);
        frame.setVisible(true);
        JTabbedPane tabs = find(area, JTabbedPane.class);
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.setSelectedIndex(i);
            frame.validate();
            // select the first row so forms are filled in and action buttons are enabled
            JTable table = find((Container) tabs.getSelectedComponent(), JTable.class);
            if (table != null && table.getRowCount() > 0) {
                table.setRowSelectionInterval(0, 0);
            }
            frame.validate();
            String name = String.format("%02d-%s-%s.png", ++counter, user.getRoleType().name().toLowerCase().replace('_', '-'),
                    tabs.getTitleAt(i).toLowerCase().replaceAll("[^a-z]+", "-"));
            save(area, new File(out, name));
        }
        frame.dispose();
    }

    private static void save(Component c, File file) {
        BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        c.paint(g);
        g.dispose();
        try {
            ImageIO.write(img, "png", file);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot write " + file, e);
        }
        System.out.println("saved " + file.getName());
    }

    private static <T> T find(Container root, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container cc) {
                T found = find(cc, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
