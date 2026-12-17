package com.library.ui.components;

import com.library.ui.theme.Theme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Reusable frosted-glass container with rounded corners, specular highlight,
 * gradient glass border, and soft ambient shadow.
 */
public class GlassPanel extends JPanel {
    private int cornerRadius = Theme.RADIUS_CARD;
    private int shadowSize = 10;
    private Color topFill = Theme.GLASS_FILL_LIGHT;
    private Color bottomFill = Theme.GLASS_FILL_DARK;
    private Color accentBorderGlow = null;
    private boolean drawShadow = true;

    public GlassPanel() {
        setOpaque(false);
    }

    public GlassPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public GlassPanel(LayoutManager layout, int cornerRadius) {
        super(layout);
        this.cornerRadius = cornerRadius;
        setOpaque(false);
    }

    public void setShadowSize(int shadowSize) {
        this.shadowSize = Math.max(0, shadowSize);
        repaint();
    }

    public void setDrawShadow(boolean drawShadow) {
        this.drawShadow = drawShadow;
        repaint();
    }

    public void setGlassTint(Color topFill, Color bottomFill) {
        this.topFill = topFill;
        this.bottomFill = bottomFill;
        repaint();
    }

    public void setAccentBorderGlow(Color accentBorderGlow) {
        this.accentBorderGlow = accentBorderGlow;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        int w = getWidth();
        int h = getHeight();
        int pad = drawShadow ? shadowSize : 0;
        float x = pad / 2f;
        float y = pad / 2f;
        float rw = Math.max(1f, w - pad);
        float rh = Math.max(1f, h - pad);

        // 1. Soft multi-layered drop shadow
        if (drawShadow && shadowSize > 0) {
            for (int i = shadowSize; i >= 1; i -= 2) {
                float alpha = (1f - (float) i / (shadowSize + 2)) * 18f;
                g2.setColor(new Color(0, 0, 0, Math.round(alpha)));
                g2.fill(new RoundRectangle2D.Float(
                        x - i * 0.25f,
                        y + i * 0.35f,
                        rw + i * 0.5f,
                        rh + i * 0.5f,
                        cornerRadius + i * 0.4f,
                        cornerRadius + i * 0.4f));
            }
        }

        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(x, y, rw, rh, cornerRadius, cornerRadius);

        // 2. Frosted translucent gradient fill
        GradientPaint fillPaint = new GradientPaint(
                x, y, topFill,
                x + rw, y + rh, bottomFill);
        g2.setPaint(fillPaint);
        g2.fill(shape);

        // 3. Subtle top specular sheen
        g2.setClip(shape);
        GradientPaint sheen = new GradientPaint(
                x, y, new Color(255, 255, 255, 24),
                x, y + rh * 0.45f, new Color(255, 255, 255, 0));
        g2.setPaint(sheen);
        g2.fillRect((int) x, (int) y, (int) rw + 1, (int) (rh * 0.45f) + 1);
        g2.setClip(null);

        // 4. Crisp gradient glass border
        Color borderStart = accentBorderGlow != null
                ? Theme.withAlpha(accentBorderGlow, 140)
                : Theme.GLASS_BORDER_TOP;
        Color borderEnd = accentBorderGlow != null
                ? Theme.withAlpha(accentBorderGlow, 35)
                : Theme.GLASS_BORDER_BOTTOM;

        GradientPaint borderPaint = new GradientPaint(x, y, borderStart, x + rw, y + rh, borderEnd);
        g2.setPaint(borderPaint);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(shape);

        g2.dispose();
    }
}
