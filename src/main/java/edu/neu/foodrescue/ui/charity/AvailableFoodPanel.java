package edu.neu.foodrescue.ui.charity;

import edu.neu.foodrescue.dao.FoodItemDao;
import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.FoodItem;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.FoodCategory;
import edu.neu.foodrescue.model.enums.RequestStatus;
import edu.neu.foodrescue.model.workrequest.ClaimApprovalRequest;
import edu.neu.foodrescue.model.workrequest.FoodClaimRequest;
import edu.neu.foodrescue.model.workrequest.FoodItemRequest;
import edu.neu.foodrescue.model.workrequest.WorkRequest;
import edu.neu.foodrescue.service.ClaimService;
import edu.neu.foodrescue.ui.common.DataTable;
import edu.neu.foodrescue.ui.common.Dialogs;
import edu.neu.foodrescue.ui.common.FormBuilder;
import edu.neu.foodrescue.ui.common.Refreshable;
import edu.neu.foodrescue.ui.common.UIStyle;
import edu.neu.foodrescue.ui.common.UrgencyRowRenderer;
import edu.neu.foodrescue.util.DataAccessException;
import edu.neu.foodrescue.util.Formats;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.table.DefaultTableModel;

/**
 * Charity Coordinator: browse food that suppliers have published, filter it,
 * and claim an item with a pickup time (creates WR2 for the Charity Manager).
 */
public class AvailableFoodPanel extends JPanel implements Refreshable {

    private static final String ALL = "All categories";

    private final UserAccount user;
    private final FoodItemDao foodDao = new FoodItemDao();
    private final WorkRequestDao requestDao = new WorkRequestDao();
    private final ClaimService claimService = new ClaimService();

    private final JComboBox<Object> categoryFilter = new JComboBox<>();
    private final JTextField allergenFilter = new JTextField(10);
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
        "ID", "Item", "Category", "Quantity", "Supplier", "Allergens", "Pickup by", "Time left", "Your claim"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DataTable table = new DataTable(model);
    private final JButton claimButton = UIStyle.primaryButton("Claim selected...");
    private final JLabel countLabel = UIStyle.muted(" ");

    private List<FoodItem> all = new ArrayList<>();
    private List<FoodItem> shown = new ArrayList<>();
    private Map<Integer, String> myClaims = new HashMap<>();
    private boolean reloading;

    public AvailableFoodPanel(UserAccount user) {
        super(new BorderLayout(0, 8));
        this.user = user;
        setBackground(UIStyle.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        categoryFilter.addItem(ALL);
        for (FoodCategory c : FoodCategory.values()) {
            categoryFilter.addItem(c);
        }
        categoryFilter.addActionListener(e -> fillTable());
        allergenFilter.addActionListener(e -> fillTable());
        allergenFilter.setToolTipText("Hide items whose allergens mention this word, e.g. nuts. Press Enter.");

        table.setColumnWidths(40, 170, 110, 90, 140, 110, 125, 75, 150);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new UrgencyRowRenderer<FoodItem>(
                row -> row >= 0 && row < shown.size() ? shown.get(row) : null, f -> true));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !reloading) {
                updateButton();
            }
        });

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UIStyle.subtitle("Food available for rescue"), BorderLayout.WEST);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(filterLabel("Category"));
        filters.add(categoryFilter);
        filters.add(filterLabel("Avoid allergen"));
        filters.add(allergenFilter);
        JButton apply = UIStyle.secondaryButton("Filter");
        apply.addActionListener(e -> fillTable());
        JButton reload = UIStyle.secondaryButton("Refresh");
        reload.addActionListener(e -> refresh());
        filters.add(apply);
        filters.add(reload);
        top.add(filters, BorderLayout.EAST);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottom.setOpaque(false);
        bottom.add(claimButton);
        bottom.add(countLabel);
        bottom.add(UIStyle.muted("Red = under 2 hours left, amber = under 6 hours. Claims go to your Charity Manager first."));
        claimButton.addActionListener(e -> claimSelected());

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        refresh();
    }

    private static JLabel filterLabel(String text) {
        JLabel l = new JLabel(text);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4)); // room so the last letter is not clipped
        return l;
    }

    @Override
    public void refresh() {
        try {
            all = foodDao.findAvailable();
            myClaims = loadMyClaims();
        } catch (DataAccessException ex) {
            all = new ArrayList<>();
            myClaims = new HashMap<>();
            Dialogs.error(this, ex.getMessage());
        }
        fillTable();
    }

    /** foodItemId -> progress of this organization's open claim on it. */
    private Map<Integer, String> loadMyClaims() {
        Map<Integer, String> map = new HashMap<>();
        for (WorkRequest r : requestDao.findByCharityOrg(user.getOrganizationId())) {
            if (!(r instanceof FoodItemRequest fr) || fr.getFoodItemId() == null || !r.getStatus().isOpen()) {
                continue;
            }
            String progress = null;
            if (r instanceof ClaimApprovalRequest && r.getStatus() == RequestStatus.PENDING) {
                progress = "With your manager";
            } else if (r instanceof FoodClaimRequest) {
                progress = r.getStatus() == RequestStatus.PENDING ? "Sent to supplier" : "Accepted: pick up";
            }
            if (progress != null) {
                map.merge(fr.getFoodItemId(), progress, (oldV, newV) -> newV.startsWith("With") ? oldV : newV);
            }
        }
        return map;
    }

    private void fillTable() {
        Object cat = categoryFilter.getSelectedItem();
        String avoid = allergenFilter.getText().trim().toLowerCase(Locale.ROOT);
        reloading = true;
        try {
            table.clearSelection();
            model.setRowCount(0);
            shown = new ArrayList<>();
            for (FoodItem f : all) {
                if (cat instanceof FoodCategory c && f.getCategory() != c) {
                    continue;
                }
                if (!avoid.isEmpty() && f.getAllergens() != null
                        && f.getAllergens().toLowerCase(Locale.ROOT).contains(avoid)) {
                    continue;
                }
                shown.add(f);
                model.addRow(new Object[]{f.getId(), f.getName(), f.getCategory(),
                    Formats.qty(f.getQuantity()) + " " + f.getUnit(), f.getSupplierOrgName(),
                    f.getAllergens() == null ? "None listed" : f.getAllergens(),
                    Formats.dateTime(f.getPickupDeadline()), Formats.timeLeft(f),
                    myClaims.getOrDefault(f.getId(), "")});
            }
        } finally {
            reloading = false;
        }
        countLabel.setText(shown.size() + " of " + all.size() + " listings shown.");
        updateButton();
    }

    private FoodItem selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0 || viewRow >= table.getRowCount()) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow < shown.size() ? shown.get(modelRow) : null;
    }

    private void updateButton() {
        FoodItem f = selected();
        claimButton.setEnabled(f != null && !myClaims.containsKey(f.getId()));
    }

    private void claimSelected() {
        FoodItem f = selected();
        if (f == null) {
            return;
        }
        // default pickup: in 1 hour, but never after the store's deadline
        LocalDateTime suggested = LocalDateTime.now().plusHours(1);
        if (suggested.isAfter(f.getPickupDeadline())) {
            suggested = f.getPickupDeadline().minusMinutes(5);
        }
        JSpinner pickup = new JSpinner(new SpinnerDateModel(
                Date.from(suggested.atZone(ZoneId.systemDefault()).toInstant()), null, null, Calendar.MINUTE));
        pickup.setEditor(new JSpinner.DateEditor(pickup, "yyyy-MM-dd HH:mm"));
        JTextField note = new JTextField(24);
        JPanel form = new FormBuilder()
                .addFull(UIStyle.subtitle(f.getName() + " - " + Formats.qty(f.getQuantity()) + " " + f.getUnit()))
                .addFull(UIStyle.muted("From " + f.getSupplierOrgName() + ". Store deadline: "
                        + Formats.dateTime(f.getPickupDeadline())))
                .add("Pickup time *", pickup)
                .add("Note for manager", note)
                .build();
        int choice = JOptionPane.showConfirmDialog(this, form, "Claim food", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        LocalDateTime pickupTime = LocalDateTime.ofInstant(((Date) pickup.getValue()).toInstant(),
                ZoneId.systemDefault()).withSecond(0).withNano(0);
        if (note.getText().length() > 300) {
            Dialogs.warn(this, "Note must be 300 characters or fewer.");
            return;
        }
        try {
            claimService.requestClaim(user, f.getId(), pickupTime, note.getText());
            Dialogs.info(this, "Claim for \"" + f.getName() + "\" sent to your Charity Manager for approval.");
        } catch (IllegalStateException ex) {
            Dialogs.warn(this, ex.getMessage());
        } catch (DataAccessException ex) {
            Dialogs.error(this, ex.getMessage());
        }
        refresh();
    }
}
