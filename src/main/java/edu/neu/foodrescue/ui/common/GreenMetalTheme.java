package edu.neu.foodrescue.ui.common;

import java.awt.Font;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;

/**
 * A theme for Swing's built-in Metal look and feel: green accents and Segoe UI fonts.
 * Uses only the standard JDK (javax.swing.plaf.metal), no third-party UI library.
 */
public class GreenMetalTheme extends DefaultMetalTheme {

    private static final ColorUIResource PRIMARY1 = new ColorUIResource(0x1B5E20); // focus, dark accents
    private static final ColorUIResource PRIMARY2 = new ColorUIResource(0x81C784); // selection, scrollbar thumb
    private static final ColorUIResource PRIMARY3 = new ColorUIResource(0xC8E6C9); // light highlights
    private static final ColorUIResource SECONDARY1 = new ColorUIResource(0x9E9E9E); // borders
    private static final ColorUIResource SECONDARY2 = new ColorUIResource(0xD0D0D0); // inactive / disabled
    private static final ColorUIResource SECONDARY3 = new ColorUIResource(0xF5F7F5); // control background

    private static final FontUIResource CONTROL = new FontUIResource("Segoe UI", Font.PLAIN, 13);
    private static final FontUIResource SMALL = new FontUIResource("Segoe UI", Font.PLAIN, 12);

    @Override
    public String getName() { return "Food Rescue Green"; }

    @Override protected ColorUIResource getPrimary1() { return PRIMARY1; }
    @Override protected ColorUIResource getPrimary2() { return PRIMARY2; }
    @Override protected ColorUIResource getPrimary3() { return PRIMARY3; }
    @Override protected ColorUIResource getSecondary1() { return SECONDARY1; }
    @Override protected ColorUIResource getSecondary2() { return SECONDARY2; }
    @Override protected ColorUIResource getSecondary3() { return SECONDARY3; }

    @Override public FontUIResource getControlTextFont() { return CONTROL; }
    @Override public FontUIResource getSystemTextFont() { return CONTROL; }
    @Override public FontUIResource getUserTextFont() { return CONTROL; }
    @Override public FontUIResource getMenuTextFont() { return CONTROL; }
    @Override public FontUIResource getWindowTitleFont() { return CONTROL; }
    @Override public FontUIResource getSubTextFont() { return SMALL; }
}
