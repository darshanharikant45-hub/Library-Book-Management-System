package com.library.ui.components;

import com.library.ui.theme.Theme;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Rounded glassmorphic button with smooth hover/press animation and subtle glow.
 */
public class GlassButton extends JButton {
    public enum Variant {
        PRIMARY,
        SECONDARY,
        SUCCESS,
        DANGER,
        GHOST
    }

    private Variant variant;
    private int cornerRadius = Theme.RADIUS_CONTROL;
    private float hoverProgress = 0f;
    private boolean hovered = false;
    private boolean pressed = false;
    private boolean active = false;
    private final Timer animTimer;

    public GlassButton(String text) {
        this(text, null, Variant.SECONDARY);
    }

    public GlassButton(String text, Variant variant) {
        this(text, null, variant);
    }

    public GlassButton(String text, Icon icon, Variant variant) {
        super(text, icon);
        this.variant = variant;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setForeground(Theme.TEXT_PRIMARY);
        setFont(Theme.fontSemiBold(13f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(9, 16, 9, 16));
        setIconTextGap(8);

        animTimer = new Timer(16, e -> {
            float target = hovered ? 1f : 0f;
            float diff = target - hoverProgress;
            if (Math.abs(diff) < 0.04f) {
                hoverProgress = target;
                ((Timer) e.getSource()).stop();
            } else {
                hoverProgress += diff * 0.25f;
            }
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!isEnabled()) return;
                hovered = true;
                animTimer.start();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                animTimer.start();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) return;
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    public void setActive(boolean active) {
        this.active = active;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        float pressOffset = pressed ? 1.0f : 0f;
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(
                1f, 1f + pressOffset, w - 2f, h - 2f - pressOffset, cornerRadius, cornerRadius);

        float factor = Math.max(hoverProgress, active ? 0.85f : 0f);

        Color baseStart;
        Color baseEnd;
        Color borderColor;

        switch (variant) {
            case PRIMARY:
                baseStart = Theme.interpolate(new Color(56, 189, 248, 175), new Color(56, 189, 248, 225), factor);
                baseEnd = Theme.interpolate(new Color(99, 102, 241, 175), new Color(129, 140, 248, 225), factor);
                borderColor = Theme.withAlpha(Color.WHITE, Math.round(90 + 70 * factor));
                break;
            case SUCCESS:
                baseStart = Theme.interpolate(new Color(16, 185, 129, 150), new Color(52, 211, 153, 210), factor);
                baseEnd = Theme.interpolate(new Color(5, 150, 105, 150), new Color(16, 185, 129, 210), factor);
                borderColor = Theme.withAlpha(Theme.ACCENT_SUCCESS, 160);
                break;
            case DANGER:
                baseStart = Theme.interpolate(new Color(239, 68, 68, 90), new Color(248, 113, 113, 170), factor);
                baseEnd = Theme.interpolate(new Color(185, 28, 28, 90), new Color(220, 38, 38, 170), factor);
                borderColor = Theme.withAlpha(Theme.ACCENT_DANGER, Math.round(90 + 90 * factor));
                break;
            case GHOST:
                baseStart = new Color(255, 255, 255, Math.round(factor * 36));
                baseEnd = new Color(255, 255, 255, Math.round(factor * 18));
                borderColor = new Color(255, 255, 255, Math.round(factor * 65));
                break;
            case SECONDARY:
            default:
                baseStart = Theme.interpolate(new Color(255, 255, 255, 26), new Color(255, 255, 255, 52), factor);
                baseEnd = Theme.interpolate(new Color(255, 255, 255, 12), new Color(255, 255, 255, 28), factor);
                borderColor = new Color(255, 255, 255, Math.round(45 + 60 * factor));
                break;
        }

        if (!isEnabled()) {
            baseStart = new Color(255, 255, 255, 14);
            baseEnd = new Color(255, 255, 255, 8);
            borderColor = new Color(255, 255, 255, 20);
        }

        if (variant != Variant.GHOST || factor > 0.02f) {
            g2.setPaint(new GradientPaint(0, 0, baseStart, w, h, baseEnd));
            g2.fill(shape);

            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1.1f));
            g2.draw(shape);
        }

        // Draw icon and text centered (or left-aligned if horizontalAlignment == LEFT)
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        Icon icon = getIcon();
        String text = getText() != null ? getText() : "";
        int iconW = icon != null ? icon.getIconWidth() : 0;
        int textW = !text.isEmpty() ? fm.stringWidth(text) : 0;
        int gap = (icon != null && !text.isEmpty()) ? getIconTextGap() : 0;
        int totalW = iconW + gap + textW;

        int startX;
        if (getHorizontalAlignment() == LEFT) {
            Insets insets = getInsets();
            startX = insets.left;
        } else {
            startX = (w - totalW) / 2;
        }

        if (icon != null) {
            int iconY = Math.round((h - icon.getIconHeight()) / 2f + pressOffset);
            icon.paintIcon(this, g2, startX, iconY);
            startX += iconW + gap;
        }

        if (!text.isEmpty()) {
            g2.setColor(isEnabled() ? getForeground() : Theme.TEXT_MUTED);
            int textY = Math.round((h - fm.getHeight()) / 2f + fm.getAscent() + pressOffset);
            g2.drawString(text, startX, textY);
        }

        g2.dispose();
    }
}
