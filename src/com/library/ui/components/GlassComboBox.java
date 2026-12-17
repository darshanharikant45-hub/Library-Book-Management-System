package com.library.ui.components;

import com.library.ui.theme.Theme;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;

/**
 * Rounded glassmorphic combo box with custom dark-frosted popup list.
 */
public class GlassComboBox<E> extends JComboBox<E> {
    private int cornerRadius = Theme.RADIUS_CONTROL;

    public GlassComboBox(E[] items) {
        super(items);
        initStyle();
    }

    public GlassComboBox() {
        super();
        initStyle();
    }

    private void initStyle() {
        setOpaque(false);
        setForeground(Theme.TEXT_PRIMARY);
        setFont(Theme.fontRegular(13.5f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(6, 12, 6, 8));

        setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(Theme.TEXT_SECONDARY);
                        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        GeneralPath p = new GeneralPath();
                        p.moveTo(cx - 4, cy - 2);
                        p.lineTo(cx, cy + 3);
                        p.lineTo(cx + 4, cy - 2);
                        g2.draw(p);
                        g2.dispose();
                    }
                };
                btn.setOpaque(false);
                btn.setContentAreaFilled(false);
                btn.setBorderPainted(false);
                btn.setFocusPainted(false);
                return btn;
            }

            @Override
            protected ComboPopup createPopup() {
                BasicComboPopup popup = new BasicComboPopup(comboBox) {
                    @Override
                    protected void configurePopup() {
                        super.configurePopup();
                        setBorder(new EmptyBorder(4, 4, 4, 4));
                        setBackground(new Color(22, 30, 58));
                    }
                };
                popup.getList().setBackground(new Color(22, 30, 58));
                popup.getList().setForeground(Theme.TEXT_PRIMARY);
                popup.getList().setSelectionBackground(Theme.withAlpha(Theme.ACCENT_PRIMARY, 95));
                popup.getList().setSelectionForeground(Theme.TEXT_PRIMARY);
                return popup;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                // Handled by paintComponent
            }
        });

        setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setBorder(new EmptyBorder(7, 10, 7, 10));
                setFont(Theme.fontRegular(13f));
                if (index == -1) {
                    setOpaque(false);
                    setForeground(Theme.TEXT_PRIMARY);
                } else {
                    setOpaque(true);
                    setBackground(isSelected ? new Color(56, 189, 248, 80) : new Color(22, 30, 58));
                    setForeground(Theme.TEXT_PRIMARY);
                }
                return this;
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, cornerRadius, cornerRadius);

        g2.setColor(new Color(255, 255, 255, 22));
        g2.fill(shape);

        g2.setColor(new Color(255, 255, 255, 52));
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(shape);
        g2.dispose();

        super.paintComponent(g);
    }
}
