package edu.neu.foodrescue.ui.charity;

import edu.neu.foodrescue.dao.FoodNeedDao;
import edu.neu.foodrescue.model.FoodNeed;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.FoodCategory;
import edu.neu.foodrescue.service.FoodNeedService;
import edu.neu.foodrescue.ui.common.CrudPanel;
import edu.neu.foodrescue.ui.common.Dialogs;
import edu.neu.foodrescue.ui.common.FormBuilder;
import edu.neu.foodrescue.ui.common.UIStyle;
import edu.neu.foodrescue.util.Formats;
import edu.neu.foodrescue.util.Validator;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;

/** Charity Coordinator: post what the charity needs; each need is sent to suppliers as WR4. */
public class FoodNeedsPanel extends CrudPanel<FoodNeed> {

    private final UserAccount user;
    private final FoodNeedDao needDao = new FoodNeedDao();
    private final FoodNeedService service = new FoodNeedService();
    private Map<Integer, String> responses = new HashMap<>();
    private int lastSentCount;

    private final JComboBox<FoodCategory> categoryCombo = new JComboBox<>(FoodCategory.values());
    private final JTextField quantityField = new JTextField();
    private final JTextField descriptionField = new JTextField();
    private final JSpinner neededBySpinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));

    public FoodNeedsPanel(UserAccount user) {
        super("Food needs of " + user.getOrganizationName(),
                new String[]{"ID", "Category", "Quantity", "Description", "Needed by", "Supplier responses"});
        this.user = user;
        neededBySpinner.setEditor(new JSpinner.DateEditor(neededBySpinner, "yyyy-MM-dd"));
        init();
    }

    @Override
    protected List<FoodNeed> loadItems() {
        List<FoodNeed> list = needDao.findByCharityOrg(user.getOrganizationId());
        responses = new HashMap<>();
        for (FoodNeed n : list) {
            responses.put(n.getId(), service.responseSummary(n.getId()));
        }
        return list;
    }

    @Override
    protected Object[] toRow(FoodNeed n) {
        String by = Formats.date(n.getNeededBy()) + (n.isExpired() ? " (past)" : "");
        return new Object[]{n.getId(), n.getCategory(), Formats.qty(n.getQuantity()),
            n.getDescription() == null ? "" : n.getDescription(), by, responses.getOrDefault(n.getId(), "-")};
    }

    @Override
    protected JPanel buildForm() {
        return new FormBuilder()
                .add("Category *", categoryCombo)
                .add("Quantity *", quantityField)
                .add("Description", descriptionField)
                .add("Needed by *", neededBySpinner)
                .addFull(UIStyle.muted("<html>e.g. \"30 kg vegetables for Friday soup kitchen\". "
                        + "New needs are sent to every supplier enterprise.</html>"))
                .build();
    }

    @Override
    protected void fillForm(FoodNeed n) {
        categoryCombo.setSelectedItem(n.getCategory());
        quantityField.setText(Formats.qty(n.getQuantity()));
        descriptionField.setText(n.getDescription() == null ? "" : n.getDescription());
        neededBySpinner.setValue(Date.from(n.getNeededBy().atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    @Override
    protected void clearForm() {
        categoryCombo.setSelectedIndex(0);
        quantityField.setText("");
        descriptionField.setText("");
        neededBySpinner.setValue(Date.from(LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    @Override
    protected FoodNeed readForm(FoodNeed existing) {
        double qty = Validator.parsePositive(quantityField.getText());
        String description = descriptionField.getText().trim();
        LocalDate neededBy = LocalDate.ofInstant(((Date) neededBySpinner.getValue()).toInstant(), ZoneId.systemDefault());
        if (qty <= 0 || qty > 100000) {
            Dialogs.warn(this, "Quantity must be a positive number.");
            return null;
        }
        if (description.length() > 300) {
            Dialogs.warn(this, "Description must be 300 characters or fewer.");
            return null;
        }
        if (neededBy.isBefore(LocalDate.now())) {
            Dialogs.warn(this, "The needed-by date cannot be in the past.");
            return null;
        }
        if (neededBy.isAfter(LocalDate.now().plusDays(30))) {
            Dialogs.warn(this, "Please post needs for the next 30 days only.");
            return null;
        }
        FoodNeed n = existing == null ? new FoodNeed() : existing;
        n.setCategory((FoodCategory) categoryCombo.getSelectedItem());
        n.setQuantity(qty);
        n.setDescription(description.isEmpty() ? null : description);
        n.setNeededBy(neededBy);
        return n;
    }

    @Override
    protected void create(FoodNeed n) {
        lastSentCount = service.postNeed(user, n);
    }

    @Override
    protected void update(FoodNeed n) {
        service.updateNeed(n);
    }

    @Override
    protected void delete(FoodNeed n) {
        service.deleteNeed(n);
    }

    @Override
    protected String describe(FoodNeed n) {
        return Formats.qty(n.getQuantity()) + " x " + n.getCategory();
    }

    @Override
    protected String addedMessage(FoodNeed n) {
        return "Need posted and sent to " + lastSentCount + " supplier enterprise(s).";
    }

    @Override
    protected String deleteWarning(FoodNeed n) {
        return "Suppliers will no longer see this need.";
    }
}
