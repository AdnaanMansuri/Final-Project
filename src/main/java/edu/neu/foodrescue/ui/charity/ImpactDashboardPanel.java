package edu.neu.foodrescue.ui.charity;

import edu.neu.foodrescue.dao.FoodNeedDao;
import edu.neu.foodrescue.dao.OrganizationDao;
import edu.neu.foodrescue.dao.WorkRequestDao;
import edu.neu.foodrescue.model.FoodNeed;
import edu.neu.foodrescue.model.Organization;
import edu.neu.foodrescue.model.UserAccount;
import edu.neu.foodrescue.model.enums.FoodCategory;
import edu.neu.foodrescue.model.enums.RequestStatus;
import edu.neu.foodrescue.model.workrequest.ClaimApprovalRequest;
import edu.neu.foodrescue.model.workrequest.FoodClaimRequest;
import edu.neu.foodrescue.model.workrequest.WorkRequest;
import edu.neu.foodrescue.ui.common.BarChartPanel;
import edu.neu.foodrescue.ui.common.DataTable;
import edu.neu.foodrescue.ui.common.Dialogs;
import edu.neu.foodrescue.ui.common.Refreshable;
import edu.neu.foodrescue.ui.common.StatCard;
import edu.neu.foodrescue.ui.common.UIStyle;
import edu.neu.foodrescue.util.DataAccessException;
import edu.neu.foodrescue.util.Formats;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Charity Manager: how much food this charity enterprise has rescued, built from completed
 * WR3 food claims. Stat tiles for the headlines, a bar chart by category, and a table view.
 */
public class ImpactDashboardPanel extends JPanel implements Refreshable {

    /** Rough estimate shown on the dashboard: one unit of food feeds about two people. */
    private static final int MEALS_PER_UNIT = 2;

    private final UserAccount user;
    private final WorkRequestDao requestDao = new WorkRequestDao();

    private final StatCard rescuedCard = new StatCard("Units of food rescued", UIStyle.PRIMARY_DARK);
    private final StatCard mealsCard = new StatCard("Estimated meals (~2 per unit)", UIStyle.PRIMARY);
    private final StatCard pickupsCard = new StatCard("Pickups completed", UIStyle.PRIMARY);
    private final StatCard awaitingCard = new StatCard("Claims awaiting your approval", UIStyle.DANGER);
    private final StatCard scheduledCard = new StatCard("Pickups scheduled", UIStyle.AMBER);
    private final StatCard needsCard = new StatCard("Open food needs", UIStyle.AMBER);
    private final BarChartPanel chart = new BarChartPanel(UIStyle.PRIMARY, "units");

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Item", "Amount", "Category", "From", "For", "Picked up"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public ImpactDashboardPanel(UserAccount user) {
        super(new BorderLayout(0, 12));
        this.user = user;
        setBackground(UIStyle.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UIStyle.subtitle("Impact of " + user.getEnterpriseName()), BorderLayout.WEST);
        JButton reload = UIStyle.secondaryButton("Refresh");
        reload.addActionListener(e -> refresh());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(reload);
        top.add(right, BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(2, 3, 12, 12));
        cards.setOpaque(false);
        cards.add(rescuedCard);
        cards.add(mealsCard);
        cards.add(pickupsCard);
        cards.add(awaitingCard);
        cards.add(scheduledCard);
        cards.add(needsCard);

        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.setOpaque(false);
        north.add(top, BorderLayout.NORTH);
        north.add(cards, BorderLayout.CENTER);

        JPanel chartBox = box("Units rescued by food category", new JScrollPane(chart));
        JTable table = new DataTable(model);
        UIStyle.styleTable(table);
        JPanel tableBox = box("Recent rescues", new JScrollPane(table));
        JPanel center = new JPanel(new GridLayout(1, 2, 12, 0));
        center.setOpaque(false);
        center.add(chartBox);
        center.add(tableBox);

        add(north, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        refresh();
    }

    private static JPanel box(String title, java.awt.Component content) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC8E6C9)),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        p.add(UIStyle.subtitle(title), BorderLayout.NORTH);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    @Override
    public void refresh() {
        try {
            List<WorkRequest> requests = requestDao.findByCharityEnterprise(user.getEnterpriseId());
            Map<String, Double> byCategory = new LinkedHashMap<>();
            for (FoodCategory c : FoodCategory.values()) {
                byCategory.put(c.toString(), 0.0);
            }
            double units = 0;
            int pickups = 0;
            int awaiting = 0;
            int scheduled = 0;
            model.setRowCount(0);

            for (WorkRequest r : requests) {
                if (r instanceof ClaimApprovalRequest && r.getStatus() == RequestStatus.PENDING) {
                    awaiting++;
                } else if (r instanceof FoodClaimRequest fc) {
                    if (fc.getStatus() == RequestStatus.ACCEPTED) {
                        scheduled++;
                    } else if (fc.getStatus() == RequestStatus.COMPLETED) {
                        pickups++;
                        units += fc.getFoodQuantity();
                        if (fc.getFoodCategory() != null) {
                            byCategory.merge(fc.getFoodCategory().toString(), fc.getFoodQuantity(), Double::sum);
                        }
                        model.addRow(new Object[]{fc.getFoodItemName(), fc.getFoodAmount(), fc.getFoodCategory(),
                            fc.getSupplierOrgName(), fc.getCharityOrgName(), Formats.dateTime(fc.getResolveDate())});
                    }
                }
            }

            int openNeeds = 0;
            FoodNeedDao needDao = new FoodNeedDao();
            for (Organization o : new OrganizationDao().findByEnterprise(user.getEnterpriseId())) {
                for (FoodNeed n : needDao.findByCharityOrg(o.getId())) {
                    if (!n.isExpired()) {
                        openNeeds++;
                    }
                }
            }

            rescuedCard.setValue(Formats.qty(units));
            mealsCard.setValue(String.valueOf(Math.round(units * MEALS_PER_UNIT)));
            pickupsCard.setValue(String.valueOf(pickups));
            awaitingCard.setValue(String.valueOf(awaiting));
            scheduledCard.setValue(String.valueOf(scheduled));
            needsCard.setValue(String.valueOf(openNeeds));

            // show only categories with rescued food, largest first
            Map<String, Double> chartData = new LinkedHashMap<>();
            byCategory.entrySet().stream()
                    .filter(e -> e.getValue() > 0)
                    .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                    .forEach(e -> chartData.put(e.getKey(), e.getValue()));
            chart.setData(chartData);
        } catch (DataAccessException ex) {
            Dialogs.error(this, ex.getMessage());
        }
    }
}
