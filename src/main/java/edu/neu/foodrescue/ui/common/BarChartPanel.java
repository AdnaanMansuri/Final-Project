package edu.neu.foodrescue.ui.common;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;

/**
 * Minimal horizontal bar chart drawn with Java2D (no chart library).
 * One series in one hue: the panel title names it, so there is no legend.
 * Values are direct-labelled in text color at the bar end; hovering a bar shows a tooltip.
 */
public class BarChartPanel extends JPanel {

    private static final int BAR_HEIGHT = 18;
    private static final int BAR_GAP = 12;
    private static final int PAD = 16;
    private static final Color TEXT = new Color(0x212121);
    private static final Color GRID = new Color(0xEEEEEE);

    private final Color barColor;
    private final String unitLabel;
    private Map<String, Double> data = new LinkedHashMap<>();
    private final List<Rectangle> hitBoxes = new ArrayList<>();
    private final List<String> hitKeys = new ArrayList<>();

    public BarChartPanel(Color barColor, String unitLabel) {
        this.barColor = barColor;
        this.unitLabel = unitLabel;
        setBackground(Color.WHITE);
        setToolTipText(""); // registers the panel with the tooltip manager
        setPreferredSize(new Dimension(420, 220));
    }

    public void setData(Map<String, Double> data) {
        this.data = new LinkedHashMap<>(data);
        int h = PAD * 2 + Math.max(1, data.size()) * (BAR_HEIGHT + BAR_GAP);
        setPreferredSize(new Dimension(420, Math.max(160, h)));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(UIStyle.BODY);
        FontMetrics fm = g2.getFontMetrics();
        hitBoxes.clear();
        hitKeys.clear();

        double max = data.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        if (data.isEmpty() || max <= 0) {
            g2.setColor(UIStyle.TEXT_MUTED);
            String msg = "No food rescued yet - completed pickups will appear here.";
            g2.drawString(msg, PAD, PAD + fm.getAscent());
            g2.dispose();
            return;
        }

        int labelWidth = 0;
        for (String k : data.keySet()) {
            labelWidth = Math.max(labelWidth, fm.stringWidth(k));
        }
        int valueRoom = fm.stringWidth("00000 " + unitLabel);
        int x0 = PAD + labelWidth + 10;
        int plotWidth = Math.max(40, getWidth() - x0 - valueRoom - PAD);
        int plotBottom = PAD + data.size() * (BAR_HEIGHT + BAR_GAP);

        // recessive grid at quarters
        g2.setColor(GRID);
        for (int i = 1; i <= 4; i++) {
            int gx = x0 + plotWidth * i / 4;
            g2.drawLine(gx, PAD - 4, gx, plotBottom - BAR_GAP + 4);
        }
        // baseline
        g2.setColor(new Color(0xBDBDBD));
        g2.drawLine(x0, PAD - 4, x0, plotBottom - BAR_GAP + 4);

        int y = PAD;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            int w = (int) Math.round(plotWidth * (e.getValue() / max));
            int textY = y + (BAR_HEIGHT + fm.getAscent() - fm.getDescent()) / 2;

            g2.setColor(TEXT);
            g2.drawString(e.getKey(), x0 - 10 - fm.stringWidth(e.getKey()), textY);

            if (w > 0) {
                g2.setColor(barColor);
                // rounded at the data end only; square against the baseline
                g2.fillRoundRect(x0, y, w, BAR_HEIGHT, 8, 8);
                g2.fillRect(x0, y, Math.min(w, 4), BAR_HEIGHT);
            }
            g2.setColor(TEXT);
            g2.drawString(fmt(e.getValue()) + " " + unitLabel, x0 + w + 6, textY);

            hitBoxes.add(new Rectangle(0, y - BAR_GAP / 2, getWidth(), BAR_HEIGHT + BAR_GAP));
            hitKeys.add(e.getKey());
            y += BAR_HEIGHT + BAR_GAP;
        }
        g2.dispose();
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        double total = data.values().stream().mapToDouble(Double::doubleValue).sum();
        for (int i = 0; i < hitBoxes.size(); i++) {
            if (hitBoxes.get(i).contains(event.getPoint())) {
                String key = hitKeys.get(i);
                double v = data.getOrDefault(key, 0.0);
                int pct = total > 0 ? (int) Math.round(100 * v / total) : 0;
                return key + ": " + fmt(v) + " " + unitLabel + " (" + pct + "% of total)";
            }
        }
        return null;
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.1f", v);
    }
}
