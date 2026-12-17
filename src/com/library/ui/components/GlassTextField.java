package com.library.ui.components;

import com.library.ui.theme.Theme;

import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Translucent rounded text input with placeholder support and focus glow ring.
 */
public class GlassTextField extends JTextField {
    private String placeholder = "";
    private boolean focused = false;
    private int cornerRadius = Theme.RADIUS_CONTROL;
    private VectorIcon leadingIcon;

    public GlassTextField(String placeholder) {
        this.placeholder = placeholder != null ? placeholder : "";
        setOpaque(false);
        setBackground(new Color(32, 43, 76));
        setForeground(Theme.TEXT_PRIMARY);
        setCaretColor(Theme.ACCENT_PRIMARY);
        setSelectionColor(Theme.withAlpha(Theme.ACCENT_PRIMARY, 110));
        setSelectedTextColor(Theme.TEXT_PRIMARY);
        setFont(Theme.fontRegular(13.5f));
        updatePadding();

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                focused = true;
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                focused = false;
                repaint();
            }
        });
    }

    public void setLeadingIcon(VectorIcon leadingIcon) {
        this.leadingIcon = leadingIcon;
        updatePadding();
        repaint();
    }

    private void updatePadding() {
        int left = leadingIcon != null ? 38 : 14;
        setBorder(new EmptyBorder(9, left, 9, 14));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, cornerRadius, cornerRadius);

        // Solid dark-glass input background prevents translucent alpha stacking on keystrokes
        g2.setColor(focused ? new Color(40, 54, 96) : new Color(32, 43, 76));
        g2.fill(shape);

        // Leading icon
        if (leadingIcon != null) {
            int iy = (h - leadingIcon.getIconHeight()) / 2;
            leadingIcon.paintIcon(this, g2, 13, iy);
        }

        // Border / Focus glow
        if (focused) {
            g2.setColor(Theme.withAlpha(Theme.ACCENT_PRIMARY, 190));
            g2.setStroke(new BasicStroke(1.5f));
        } else {
            g2.setColor(new Color(255, 255, 255, 50));
            g2.setStroke(new BasicStroke(1.0f));
        }
        g2.draw(shape);
        g2.dispose();

        super.paintComponent(g);

        // Placeholder text when empty
        if (getText().isEmpty() && !placeholder.isEmpty()) {
            Graphics2D gp = (Graphics2D) g.create();
            gp.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            gp.setFont(getFont());
            gp.setColor(Theme.TEXT_MUTED);
            int x = getInsets().left;
            int y = (h - gp.getFontMetrics().getHeight()) / 2 + gp.getFontMetrics().getAscent();
            gp.drawString(placeholder, x, y);
            gp.dispose();
        }
    }
}
