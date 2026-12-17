package com.library.ui.panels;

import com.library.ui.theme.Theme;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Frame;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.WindowStateListener;
import java.awt.geom.Point2D;

/**
 * Ambient gradient mesh backdrop with softly drifting glowing orbs so frosted
 * glassmorphism panels have depth and luminosity behind them.
 */
public class AnimatedBackdropPanel extends JPanel {
    private double phase = 0.0;
    private final Timer animTimer;
    private Window ancestorWindow;
    private final WindowStateListener windowStateListener = e -> updateAnimationState();

    public AnimatedBackdropPanel() {
        setOpaque(true);
        animTimer = new Timer(45, e -> {
            phase += 0.012;
            repaint();
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        ancestorWindow = SwingUtilities.getWindowAncestor(this);
        if (ancestorWindow != null) {
            ancestorWindow.addWindowStateListener(windowStateListener);
        }
        updateAnimationState();
    }

    @Override
    public void removeNotify() {
        if (ancestorWindow != null) {
            ancestorWindow.removeWindowStateListener(windowStateListener);
            ancestorWindow = null;
        }
        animTimer.stop();
        super.removeNotify();
    }

    private void updateAnimationState() {
        boolean iconified = ancestorWindow instanceof Frame
                && (((Frame) ancestorWindow).getExtendedState() & Frame.ICONIFIED) != 0;
        if (iconified) {
            animTimer.stop();
        } else if (!animTimer.isRunning()) {
            animTimer.start();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // Deep base gradient
        g2.setPaint(new GradientPaint(0, 0, Theme.BG_TOP_LEFT, w, h, Theme.BG_BOTTOM_RIGHT));
        g2.fillRect(0, 0, w, h);

        // Floating luminous orbs
        drawOrb(g2,
                (float) (w * (0.18 + 0.05 * Math.sin(phase))),
                (float) (h * (0.20 + 0.04 * Math.cos(phase * 0.8))),
                Math.max(w, h) * 0.38f,
                Theme.ORB_INDIGO);

        drawOrb(g2,
                (float) (w * (0.82 + 0.06 * Math.cos(phase * 0.7))),
                (float) (h * (0.25 + 0.05 * Math.sin(phase * 1.1))),
                Math.max(w, h) * 0.34f,
                Theme.ORB_CYAN);

        drawOrb(g2,
                (float) (w * (0.68 + 0.05 * Math.sin(phase * 0.6))),
                (float) (h * (0.80 + 0.04 * Math.cos(phase * 0.9))),
                Math.max(w, h) * 0.36f,
                Theme.ORB_FUCHSIA);

        drawOrb(g2,
                (float) (w * (0.24 + 0.04 * Math.cos(phase * 0.5))),
                (float) (h * (0.78 + 0.05 * Math.sin(phase * 0.7))),
                Math.max(w, h) * 0.28f,
                Theme.ORB_EMERALD);

        g2.dispose();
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
