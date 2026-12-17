package com.library.ui.components;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Resolution-independent Java2D vector icons for navigation, actions, and KPI cards.
 */
public class VectorIcon implements Icon {
    public enum Type {
        DASHBOARD,
        BOOK,
        CIRCULATION,
        SEARCH,
        PLUS,
        EDIT,
        TRASH,
        CHECK,
        ALERT,
        CLOSE,
        MINIMIZE,
        MAXIMIZE,
        RETURN_ARROW,
        SPARKLE
    }

    private final Type type;
    private final int size;
    private final Color color;

    public VectorIcon(Type type, int size, Color color) {
        this.type = type;
        this.size = size;
        this.color = color;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        g2.setColor(color);
        float stroke = Math.max(1.5f, size / 11f);
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        float s = size;
        switch (type) {
            case DASHBOARD: {
                float gap = s * 0.12f;
                float box = (s - gap * 3) / 2f;
                g2.draw(new RoundRectangle2D.Float(gap, gap, box, box, 4, 4));
                g2.draw(new RoundRectangle2D.Float(gap * 2 + box, gap, box, box, 4, 4));
                g2.draw(new RoundRectangle2D.Float(gap, gap * 2 + box, box, box, 4, 4));
                g2.draw(new RoundRectangle2D.Float(gap * 2 + box, gap * 2 + box, box, box, 4, 4));
                break;
            }
            case BOOK: {
                g2.draw(new RoundRectangle2D.Float(s * 0.18f, s * 0.12f, s * 0.64f, s * 0.76f, 4, 4));
                g2.draw(new Line2D.Float(s * 0.34f, s * 0.12f, s * 0.34f, s * 0.88f));
                g2.draw(new Line2D.Float(s * 0.45f, s * 0.34f, s * 0.68f, s * 0.34f));
                g2.draw(new Line2D.Float(s * 0.45f, s * 0.50f, s * 0.64f, s * 0.50f));
                break;
            }
            case CIRCULATION: {
                g2.draw(new Arc2D.Float(s * 0.16f, s * 0.16f, s * 0.68f, s * 0.68f, 35, 130, Arc2D.OPEN));
                g2.draw(new Arc2D.Float(s * 0.16f, s * 0.16f, s * 0.68f, s * 0.68f, 215, 130, Arc2D.OPEN));
                // Arrowheads
                g2.draw(new Line2D.Float(s * 0.72f, s * 0.18f, s * 0.82f, s * 0.30f));
                g2.draw(new Line2D.Float(s * 0.82f, s * 0.30f, s * 0.68f, s * 0.33f));
                g2.draw(new Line2D.Float(s * 0.28f, s * 0.82f, s * 0.18f, s * 0.70f));
                g2.draw(new Line2D.Float(s * 0.18f, s * 0.70f, s * 0.32f, s * 0.67f));
                break;
            }
            case SEARCH: {
                float r = s * 0.52f;
                g2.draw(new Ellipse2D.Float(s * 0.14f, s * 0.14f, r, r));
                g2.draw(new Line2D.Float(s * 0.59f, s * 0.59f, s * 0.85f, s * 0.85f));
                break;
            }
            case PLUS: {
                g2.draw(new Line2D.Float(s * 0.5f, s * 0.2f, s * 0.5f, s * 0.8f));
                g2.draw(new Line2D.Float(s * 0.2f, s * 0.5f, s * 0.8f, s * 0.5f));
                break;
            }
            case EDIT: {
                GeneralPath p = new GeneralPath();
                p.moveTo(s * 0.2f, s * 0.8f);
                p.lineTo(s * 0.25f, s * 0.6f);
                p.lineTo(s * 0.68f, s * 0.18f);
                p.lineTo(s * 0.82f, s * 0.32f);
                p.lineTo(s * 0.4f, s * 0.75f);
                p.closePath();
                g2.draw(p);
                break;
            }
            case TRASH: {
                g2.draw(new Line2D.Float(s * 0.18f, s * 0.28f, s * 0.82f, s * 0.28f));
                g2.draw(new Line2D.Float(s * 0.36f, s * 0.16f, s * 0.64f, s * 0.16f));
                g2.draw(new RoundRectangle2D.Float(s * 0.26f, s * 0.28f, s * 0.48f, s * 0.56f, 3, 3));
                g2.draw(new Line2D.Float(s * 0.42f, s * 0.42f, s * 0.42f, s * 0.70f));
                g2.draw(new Line2D.Float(s * 0.58f, s * 0.42f, s * 0.58f, s * 0.70f));
                break;
            }
            case CHECK: {
                GeneralPath p = new GeneralPath();
                p.moveTo(s * 0.2f, s * 0.52f);
                p.lineTo(s * 0.42f, s * 0.74f);
                p.lineTo(s * 0.82f, s * 0.28f);
                g2.draw(p);
                break;
            }
            case ALERT: {
                GeneralPath tri = new GeneralPath();
                tri.moveTo(s * 0.5f, s * 0.14f);
                tri.lineTo(s * 0.86f, s * 0.82f);
                tri.lineTo(s * 0.14f, s * 0.82f);
                tri.closePath();
                g2.draw(tri);
                g2.draw(new Line2D.Float(s * 0.5f, s * 0.4f, s * 0.5f, s * 0.6f));
                g2.draw(new Line2D.Float(s * 0.5f, s * 0.71f, s * 0.5f, s * 0.72f));
                break;
            }
            case CLOSE: {
                g2.draw(new Line2D.Float(s * 0.25f, s * 0.25f, s * 0.75f, s * 0.75f));
                g2.draw(new Line2D.Float(s * 0.75f, s * 0.25f, s * 0.25f, s * 0.75f));
                break;
            }
            case MINIMIZE: {
                g2.draw(new Line2D.Float(s * 0.22f, s * 0.55f, s * 0.78f, s * 0.55f));
                break;
            }
            case MAXIMIZE: {
                g2.draw(new RoundRectangle2D.Float(s * 0.22f, s * 0.22f, s * 0.56f, s * 0.56f, 3, 3));
                break;
            }
            case RETURN_ARROW: {
                g2.draw(new Arc2D.Float(s * 0.2f, s * 0.3f, s * 0.6f, s * 0.5f, -90, 210, Arc2D.OPEN));
                g2.draw(new Line2D.Float(s * 0.22f, s * 0.32f, s * 0.4f, s * 0.2f));
                g2.draw(new Line2D.Float(s * 0.22f, s * 0.32f, s * 0.38f, s * 0.46f));
                break;
            }
            case SPARKLE: {
                GeneralPath star = new GeneralPath();
                star.moveTo(s * 0.5f, s * 0.1f);
                star.quadTo(s * 0.5f, s * 0.5f, s * 0.9f, s * 0.5f);
                star.quadTo(s * 0.5f, s * 0.5f, s * 0.5f, s * 0.9f);
                star.quadTo(s * 0.5f, s * 0.5f, s * 0.1f, s * 0.5f);
                star.quadTo(s * 0.5f, s * 0.5f, s * 0.5f, s * 0.1f);
                g2.fill(star);
                break;
            }
        }
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
