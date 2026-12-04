package edu.neu.foodrescue.ui.common;

import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.table.JTableHeader;

/** One place for colors, fonts and component styling so every screen looks consistent. */
public final class UIStyle {

    public static final Color PRIMARY = new Color(0x2E7D32);
    public static final Color PRIMARY_DARK = new Color(0x1B5E20);
    public static final Color PRIMARY_LIGHT = new Color(0xE8F5E9);
    public static final Color DANGER = new Color(0xC62828);
    public static final Color AMBER = new Color(0xF9A825);
    public static final Color BACKGROUND = new Color(0xF5F7F5);
    public static final Color TEXT_MUTED = new Color(0x616161);

    public static final Color URGENT_RED_BG = new Color(0xFFEBEE);
    public static final Color URGENT_AMBER_BG = new Color(0xFFF8E1);
    public static final Color URGENT_GREEN_BG = new Color(0xE8F5E9);

    public static final Font TITLE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font SUBTITLE = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font BODY = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 12);

    private UIStyle() { }

    /**
     * Swing's built-in cross-platform Metal look and feel with a green theme.
     * Standard JDK only - no third-party UI framework or look-and-feel library.
     */
    public static void installLookAndFeel() {
        try {
            MetalLookAndFeel.setCurrentTheme(new GreenMetalTheme());
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception e) {
            // keep the default look and feel; the app still works
        }
        UIManager.put("TabbedPane.selected", new ColorUIResource(Color.WHITE));
        UIManager.put("TabbedPane.contentAreaColor", new ColorUIResource(BACKGROUND));
        UIManager.put("TabbedPane.focus", new ColorUIResource(BACKGROUND));
        UIManager.put("TabbedPane.tabInsets", new Insets(6, 14, 6, 14));
        UIManager.put("TabbedPane.font", new FontUIResource(BODY.deriveFont(Font.BOLD)));
        UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder(1, 4, 1, 4));
        UIManager.put("Table.cellNoFocusBorder", BorderFactory.createEmptyBorder(1, 4, 1, 4));
        UIManager.put("OptionPane.messageFont", new FontUIResource(BODY));
        UIManager.put("OptionPane.buttonFont", new FontUIResource(BODY));
        UIManager.put("ToolTip.font", new FontUIResource(BODY));
        UIManager.put("ToolTip.background", new ColorUIResource(0xFFFDE7));
    }

    public static JButton primaryButton(String text) {
        return button(text, PRIMARY, Color.WHITE);
    }

    public static JButton dangerButton(String text) {
        return button(text, DANGER, Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        return button(text, Color.WHITE, PRIMARY_DARK);
    }

    private static JButton button(String text, Color bg, Color fg) {
        return new StyledButton(text, bg, fg, bg.equals(Color.WHITE) ? PRIMARY : null);
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(TITLE);
        l.setForeground(PRIMARY_DARK);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8)); // bold text renders a little wider than measured
        return l;
    }

    public static JLabel subtitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SUBTITLE);
        l.setForeground(PRIMARY_DARK);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(SMALL);
        l.setForeground(TEXT_MUTED);
        return l;
    }

    /** Muted helper text that wraps to the width of a form instead of being cut off. */
    public static JLabel hint(String text) {
        return muted("<html><div style='width:260px'>" + text + "</div></html>");
    }

    public static void styleTable(JTable table) {
        table.setFont(BODY);
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(0xE0E0E0));
        table.setSelectionBackground(new Color(0xC8E6C9));
        table.setSelectionForeground(Color.BLACK);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        JTableHeader header = table.getTableHeader();
        header.setFont(BODY.deriveFont(Font.BOLD));
        header.setBackground(PRIMARY_LIGHT);
        header.setForeground(PRIMARY_DARK);
        header.setReorderingAllowed(false);
    }
}
