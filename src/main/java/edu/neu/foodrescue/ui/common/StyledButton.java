package edu.neu.foodrescue.ui.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;

/**
 * A flat, rounded button painted by hand with Java2D, so it looks the same under
 * any standard Swing look and feel (they otherwise ignore custom button colors).
 */
public class StyledButton extends JButton {

    private static final Color DISABLED_FILL = new Color(0xEEEEEE);
    private static final Color DISABLED_LINE = new Color(0xD6D6D6);
    private static final Color DISABLED_TEXT = new Color(0x9E9E9E);

    private final Color fill;
    private final Color text;
    private final Color line;

    /** @param line outline color, or null for a filled button without outline */
    public StyledButton(String label, Color fill, Color text, Color line) {
        super(label);
        this.fill = fill;
        this.text = text;
        this.line = line;
        setForeground(text);
        setFont(UIStyle.BODY.deriveFont(Font.BOLD));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ButtonModel m = getModel();
        int w = getWidth() - 1;
        int h = getHeight() - 1;

        Color bg;
        Color outline = line;
        if (!isEnabled()) {
            bg = DISABLED_FILL;
            outline = DISABLED_LINE;
        } else if (m.isPressed()) {
            bg = shade(fill, 0.82);
        } else if (m.isRollover()) {
            bg = fill.equals(Color.WHITE) ? UIStyle.PRIMARY_LIGHT : shade(fill, 0.9);
        } else {
            bg = fill;
        }
        g2.setColor(bg);
        g2.fillRoundRect(0, 0, w, h, 10, 10);
        if (outline != null) {
            g2.setColor(outline);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w, h, 10, 10);
        }
        if (isFocusOwner() && isEnabled()) { // keyboard focus ring
            g2.setColor(new Color(0x81C784));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(2, 2, w - 4, h - 4, 8, 8);
        }
        g2.dispose();

        setForeground(isEnabled() ? text : DISABLED_TEXT);
        super.paintComponent(g); // paints the label on top
    }

    private static Color shade(Color c, double factor) {
        return new Color((int) (c.getRed() * factor), (int) (c.getGreen() * factor), (int) (c.getBlue() * factor));
    }
}
