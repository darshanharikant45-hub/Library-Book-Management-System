package com.library.ui.panels;

import com.library.ui.theme.Theme;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * Ambient gradient mesh backdrop with glowing orbs rendered once per resize
 * so frosted glassmorphism panels have depth without triggering repaint flicker.
 */
public class AnimatedBackdropPanel extends JPanel {
    private BufferedImage cachedBackdrop;

    public AnimatedBackdropPanel() {
        setOpaque(true);
        setBackground(Theme.BG_TOP_LEFT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (cachedBackdrop == null || cachedBackdrop.getWidth() != w || cachedBackdrop.getHeight() != h) {
            cachedBackdrop = renderBackdrop(w, h);
        }
        g.drawImage(cachedBackdrop, 0, 0, null);
    }

    private BufferedImage renderBackdrop(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Deep base gradient
        g2.setPaint(new GradientPaint(0, 0, Theme.BG_TOP_LEFT, w, h, Theme.BG_BOTTOM_RIGHT));
        g2.fillRect(0, 0, w, h);

        // Static luminous orbs
        drawOrb(g2, w * 0.18f, h * 0.24f, Math.max(w, h) * 0.38f, Theme.ORB_INDIGO);
        drawOrb(g2, w * 0.85f, h * 0.22f, Math.max(w, h) * 0.34f, Theme.ORB_CYAN);
        drawOrb(g2, w * 0.70f, h * 0.82f, Math.max(w, h) * 0.36f, Theme.ORB_FUCHSIA);
        drawOrb(g2, w * 0.22f, h * 0.78f, Math.max(w, h) * 0.28f, Theme.ORB_EMERALD);

        g2.dispose();
        return img;
    }

    private void drawOrb(Graphics2D g2, float cx, float cy, float radius, Color centerColor) {
        if (radius <= 0) return;
        Color transparent = new Color(centerColor.getRed(), centerColor.getGreen(), centerColor.getBlue(), 0);
        RadialGradientPaint paint = new RadialGradientPaint(
                new Point2D.Float(cx, cy),
                radius,
                new float[]{0f, 1f},
                new Color[]{centerColor, transparent});
        g2.setPaint(paint);
        g2.fillOval(
                Math.round(cx - radius),
                Math.round(cy - radius),
                Math.round(radius * 2),
                Math.round(radius * 2));
    }
}
