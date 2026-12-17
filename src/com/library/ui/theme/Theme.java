package com.library.ui.theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Central design tokens for the Glassmorphism UI: colors, typography, and radii.
 */
public final class Theme {
    private Theme() {
    }

    // Backdrop gradient colors
    public static final Color BG_TOP_LEFT = new Color(11, 15, 34);
    public static final Color BG_BOTTOM_RIGHT = new Color(18, 28, 56);

    // Ambient glowing orb colors
    public static final Color ORB_INDIGO = new Color(99, 102, 241, 110);
    public static final Color ORB_CYAN = new Color(34, 211, 238, 90);
    public static final Color ORB_FUCHSIA = new Color(192, 132, 252, 85);
    public static final Color ORB_EMERALD = new Color(16, 185, 129, 65);

    // Glass surface tokens
    public static final Color GLASS_FILL_LIGHT = new Color(255, 255, 255, 28);
    public static final Color GLASS_FILL_DARK = new Color(255, 255, 255, 12);
    public static final Color GLASS_BORDER_TOP = new Color(255, 255, 255, 85);
    public static final Color GLASS_BORDER_BOTTOM = new Color(255, 255, 255, 22);

    // Text colors
    public static final Color TEXT_PRIMARY = new Color(245, 248, 255);
    public static final Color TEXT_SECONDARY = new Color(185, 198, 224);
    public static final Color TEXT_MUTED = new Color(132, 148, 180);

    // Brand & semantic accents
    public static final Color ACCENT_PRIMARY = new Color(56, 189, 248);     // Sky / Cyan
    public static final Color ACCENT_SECONDARY = new Color(139, 92, 246);   // Violet
    public static final Color ACCENT_SUCCESS = new Color(52, 211, 153);     // Emerald
    public static final Color ACCENT_WARNING = new Color(251, 191, 36);     // Amber
    public static final Color ACCENT_DANGER = new Color(248, 113, 113);     // Rose

    // Radii
    public static final int RADIUS_WINDOW = 22;
    public static final int RADIUS_CARD = 20;
    public static final int RADIUS_CONTROL = 14;

    private static final String PREFERRED_FONT = resolveFontFamily();

    private static String resolveFontFamily() {
        try {
            String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            Set<String> set = new HashSet<>(Arrays.asList(available));
            for (String candidate : new String[]{"Segoe UI", "Inter", "SF Pro Display", "Calibri", "Dialog"}) {
                if (set.contains(candidate)) {
                    return candidate;
                }
            }
        } catch (Exception ignored) {
        }
        return Font.SANS_SERIF;
    }

    public static Font fontTitle(float size) {
        return new Font(PREFERRED_FONT, Font.BOLD, Math.round(size));
    }

    public static Font fontSemiBold(float size) {
        return new Font(PREFERRED_FONT, Font.BOLD, Math.round(size));
    }

    public static Font fontRegular(float size) {
        return new Font(PREFERRED_FONT, Font.PLAIN, Math.round(size));
    }

    public static Color withAlpha(Color color, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), clamped);
    }

    public static Color interpolate(Color a, Color b, float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * clamped);
        int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * clamped);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * clamped);
        int al = Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * clamped);
        return new Color(r, g, bl, al);
    }
}
