package com.library.ui.components;

import com.library.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Function;

/**
 * Shared table cell renderer that draws a translucent rounded status pill.
 */
public class StatusPillRenderer extends DefaultTableCellRenderer {
    private static final Color SELECTED_ROW_BG = new Color(56, 189, 248, 52);
    private final Function<String, Color> colorMapper;

    public StatusPillRenderer(Function<String, Color> colorMapper) {
        this.colorMapper = colorMapper;
    }

    public static void styleTable(
            JTable t, int titleColumn, int statusColumn, Function<String, Color> statusColorMapper) {
        t.setOpaque(false);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 6));
        t.setRowHeight(44);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.setForeground(Theme.TEXT_PRIMARY);
        t.setFont(Theme.fontRegular(13f));
        t.setSelectionBackground(new Color(56, 189, 248, 55));
        t.setSelectionForeground(Theme.TEXT_PRIMARY);

        JTableHeader header = t.getTableHeader();
        header.setOpaque(false);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 38));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
                lbl.setOpaque(false);
                lbl.setForeground(Theme.TEXT_MUTED);
                lbl.setFont(Theme.fontSemiBold(12f));
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 6, 12));
                return lbl;
            }
        });

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            private boolean rowSelected;

            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
                rowSelected = isSelected;
                lbl.setOpaque(false);
                lbl.setForeground(col == titleColumn ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
                lbl.setFont(col == titleColumn ? Theme.fontSemiBold(13.5f) : Theme.fontRegular(13f));
                lbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return lbl;
            }

            @Override
            protected void paintComponent(Graphics g) {
                if (rowSelected) {
                    g.setColor(SELECTED_ROW_BG);
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
                super.paintComponent(g);
            }
        };

        StatusPillRenderer pillRenderer = new StatusPillRenderer(statusColorMapper);
        for (int i = 0; i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setCellRenderer(i == statusColumn ? pillRenderer : cellRenderer);
        }
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
        String status = value != null ? value.toString() : "";
        Color color = colorMapper.apply(status);

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 9)) {
            @Override
            protected void paintComponent(Graphics g) {
                if (isSelected) {
                    g.setColor(SELECTED_ROW_BG);
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
                super.paintComponent(g);
            }
        };
        wrapper.setOpaque(false);

        JLabel pill = new JLabel(status) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.withAlpha(color, 40));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        pill.setFont(Theme.fontSemiBold(11.5f));
        pill.setForeground(color);
        pill.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        wrapper.add(pill);
        return wrapper;
    }
}
