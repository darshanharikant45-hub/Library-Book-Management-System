package com.library.ui.components;

import com.library.ui.theme.Theme;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Floating rounded glass toast notification with smooth fade/slide animation.
 */
public class ToastNotification extends JComponent {
    private final String message;
    private final Color accent;
    private final VectorIcon icon;
    private float alpha = 0f;
    private boolean fadingOut = false;
    private long holdCounter = 0;

    private ToastNotification(String message, Color accent, VectorIcon.Type iconType) {
        this.message = message;
        this.accent = accent;
        this.icon = new VectorIcon(iconType, 16, accent);
        setOpaque(false);
    }

    public static void show(JLayeredPane layeredPane, String message, boolean isError) {
        if (layeredPane == null) return;

        Color accent = isError ? Theme.ACCENT_DANGER : Theme.ACCENT_SUCCESS;
        VectorIcon.Type iconType = isError ? VectorIcon.Type.ALERT : VectorIcon.Type.CHECK;
        ToastNotification toast = new ToastNotification(message, accent, iconType);

        int width = Math.min(400, Math.max(240, message.length() * 8 + 76));
        int height = 46;
        int x = layeredPane.getWidth() - width - 26;
        int y = layeredPane.getHeight() - height - 24;
        toast.setBounds(x, y, width, height);

        layeredPane.add(toast, JLayeredPane.POPUP_LAYER);
        layeredPane.revalidate();

        Timer timer = new Timer(20, null);
        timer.addActionListener(e -> {
            if (!toast.fadingOut) {
                toast.alpha = Math.min(1f, toast.alpha + 0.12f);
                if (toast.alpha >= 1f) {
                    toast.holdCounter++;
                    if (toast.holdCounter > 110) {
                        toast.fadingOut = true;
                    }
                }
            } else {
                toast.alpha = Math.max(0f, toast.alpha - 0.08f);
                if (toast.alpha <= 0f) {
                    timer.stop();
                    layeredPane.remove(toast);
                    layeredPane.repaint();
                    return;
                }
            }
            toast.repaint();
        });
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int a = Math.round(alpha * 230);
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 16, 16);

        g2.setPaint(new GradientPaint(
                0, 0, new Color(26, 36, 68, a),
                w, h, new Color(18, 25, 48, a)));
        g2.fill(shape);

        g2.setColor(Theme.withAlpha(accent, Math.round(alpha * 180)));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(shape);

        icon.paintIcon(this, g2, 15, (h - icon.getIconHeight()) / 2);

        g2.setFont(Theme.fontSemiBold(13f));
        g2.setColor(Theme.withAlpha(Theme.TEXT_PRIMARY, Math.round(alpha * 255)));
        FontMetrics fm = g2.getFontMetrics();
        int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(ellipsize(message, fm, Math.max(0, w - 56)), 40, textY);

        g2.dispose();
    }

    private static String ellipsize(String text, FontMetrics fm, int maxWidth) {
        if (text == null || fm.stringWidth(text) <= maxWidth) {
            return text == null ? "" : text;
        }
        String ellipsis = "...";
        int limit = maxWidth - fm.stringWidth(ellipsis);
        if (limit <= 0) {
            return ellipsis;
        }
        int end = text.length();
        while (end > 0 && fm.stringWidth(text.substring(0, end)) > limit) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }
}
