package com.library.ui.panels;

import com.library.model.LoanRecord;
import com.library.service.LibraryService;
import com.library.ui.components.GlassButton;
import com.library.ui.components.GlassPanel;
import com.library.ui.components.GlassScrollBarUI;
import com.library.ui.components.VectorIcon;
import com.library.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Map;

/**
 * Dashboard view featuring glassmorphic KPI stat cards, a custom Java2D category
 * distribution chart, and an active/overdue loans feed.
 */
public class DashboardPanel extends JPanel {
    private final LibraryService service;
    private final Runnable onAddBook;
    private final Runnable onIssueBook;
    private final Runnable onViewCatalog;

    private JLabel totalTitlesValue;
    private JLabel totalCopiesSub;
    private JLabel availableValue;
    private JLabel borrowedValue;
    private JLabel overdueValue;

    private CategoryChartPanel chartPanel;
    private JPanel recentLoansList;

    public DashboardPanel(
            LibraryService service,
            Runnable onAddBook,
            Runnable onIssueBook,
            Runnable onViewCatalog) {
        this.service = service;
        this.onAddBook = onAddBook;
        this.onIssueBook = onIssueBook;
        this.onViewCatalog = onViewCatalog;

        setOpaque(false);
        setLayout(new BorderLayout(0, 18));
        buildUI();
        refresh();
    }

    private void buildUI() {
        // Header row
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Library Overview");
        title.setFont(Theme.fontTitle(24f));
        title.setForeground(Theme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Real-time inventory health, circulation metrics, and category breakdown");
        subtitle.setFont(Theme.fontRegular(13.5f));
        subtitle.setForeground(Theme.TEXT_SECONDARY);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitle);

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        quickActions.setOpaque(false);

        GlassButton issueBtn = new GlassButton("Issue Book",
                new VectorIcon(VectorIcon.Type.CIRCULATION, 15, Theme.TEXT_PRIMARY),
                GlassButton.Variant.SECONDARY);
        issueBtn.addActionListener(e -> onIssueBook.run());

        GlassButton addBtn = new GlassButton("Add Book",
                new VectorIcon(VectorIcon.Type.PLUS, 15, Theme.TEXT_PRIMARY),
                GlassButton.Variant.PRIMARY);
        addBtn.addActionListener(e -> onAddBook.run());

        quickActions.add(issueBtn);
        quickActions.add(addBtn);

        header.add(titleBox, BorderLayout.WEST);
        header.add(quickActions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Center content: KPI Row + Split Bottom Row
        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.setPreferredSize(new Dimension(0, 128));

        totalTitlesValue = new JLabel("0");
        totalCopiesSub = new JLabel("0 total copies");
        kpiGrid.add(createStatCard("Catalog Titles", totalTitlesValue, totalCopiesSub,
                Theme.ACCENT_PRIMARY, VectorIcon.Type.BOOK));

        availableValue = new JLabel("0");
        kpiGrid.add(createStatCard("Available Now", availableValue, new JLabel("Ready to borrow"),
                Theme.ACCENT_SUCCESS, VectorIcon.Type.CHECK));

        borrowedValue = new JLabel("0");
        kpiGrid.add(createStatCard("Active Loans", borrowedValue, new JLabel("Currently checked out"),
                Theme.ACCENT_SECONDARY, VectorIcon.Type.CIRCULATION));

        overdueValue = new JLabel("0");
        kpiGrid.add(createStatCard("Overdue", overdueValue, new JLabel("Needs follow-up"),
                Theme.ACCENT_DANGER, VectorIcon.Type.ALERT));

        body.add(kpiGrid, BorderLayout.NORTH);

        // Bottom split: Left = Category Chart, Right = Active & Overdue Loans
        JPanel bottomGrid = new JPanel(new GridLayout(1, 2, 18, 0));
        bottomGrid.setOpaque(false);

        GlassPanel chartCard = new GlassPanel(new BorderLayout(0, 12));
        chartCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JLabel chartTitle = new JLabel("Collection by Category");
        chartTitle.setFont(Theme.fontSemiBold(16f));
        chartTitle.setForeground(Theme.TEXT_PRIMARY);
        chartCard.add(chartTitle, BorderLayout.NORTH);

        chartPanel = new CategoryChartPanel();
        chartCard.add(chartPanel, BorderLayout.CENTER);
        bottomGrid.add(chartCard);

        GlassPanel loansCard = new GlassPanel(new BorderLayout(0, 12));
        loansCard.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel loansHeader = new JPanel(new BorderLayout());
        loansHeader.setOpaque(false);
        JLabel loansTitle = new JLabel("Active & Overdue Loans");
        loansTitle.setFont(Theme.fontSemiBold(16f));
        loansTitle.setForeground(Theme.TEXT_PRIMARY);
        GlassButton browseBtn = new GlassButton("Open Catalog", GlassButton.Variant.GHOST);
        browseBtn.setFont(Theme.fontSemiBold(12f));
        browseBtn.addActionListener(e -> onViewCatalog.run());
        loansHeader.add(loansTitle, BorderLayout.WEST);
        loansHeader.add(browseBtn, BorderLayout.EAST);
        loansCard.add(loansHeader, BorderLayout.NORTH);

        recentLoansList = new JPanel();
        recentLoansList.setOpaque(false);
        recentLoansList.setLayout(new BoxLayout(recentLoansList, BoxLayout.Y_AXIS));

        JScrollPane scroll = new JScrollPane(recentLoansList);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUI(new GlassScrollBarUI());
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        loansCard.add(scroll, BorderLayout.CENTER);

        bottomGrid.add(loansCard);
        body.add(bottomGrid, BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
    }

    private GlassPanel createStatCard(
            String label,
            JLabel valueLabel,
            JLabel subLabel,
            Color accent,
            VectorIcon.Type iconType) {
        GlassPanel card = new GlassPanel(new BorderLayout(12, 6));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.setAccentBorderGlow(accent);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel title = new JLabel(label);
        title.setFont(Theme.fontRegular(13f));
        title.setForeground(Theme.TEXT_SECONDARY);

        JLabel iconBadge = new JLabel(new VectorIcon(iconType, 18, accent)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.withAlpha(accent, 36));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        iconBadge.setPreferredSize(new Dimension(34, 34));
        iconBadge.setHorizontalAlignment(JLabel.CENTER);

        top.add(title, BorderLayout.WEST);
        top.add(iconBadge, BorderLayout.EAST);

        valueLabel.setFont(Theme.fontTitle(28f));
        valueLabel.setForeground(Theme.TEXT_PRIMARY);

        subLabel.setFont(Theme.fontRegular(12f));
        subLabel.setForeground(Theme.TEXT_MUTED);

        card.add(top, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subLabel, BorderLayout.SOUTH);
        return card;
    }

    public void refresh() {
        totalTitlesValue.setText(String.valueOf(service.getTotalTitles()));
        totalCopiesSub.setText(service.getTotalCopies() + " total copies in library");
        availableValue.setText(String.valueOf(service.getAvailableCopies()));
        borrowedValue.setText(String.valueOf(service.getActiveBorrowCount()));
        overdueValue.setText(String.valueOf(service.getOverdueCount()));

        chartPanel.setData(service.getCategoryDistribution());

        recentLoansList.removeAll();
        List<LoanRecord> activeLoans = service.getActiveLoans();
        if (activeLoans.isEmpty()) {
            JLabel empty = new JLabel("No active loans right now.");
            empty.setFont(Theme.fontRegular(13f));
            empty.setForeground(Theme.TEXT_MUTED);
            recentLoansList.add(empty);
        } else {
            for (LoanRecord loan : activeLoans) {
                recentLoansList.add(createLoanRow(loan));
                recentLoansList.add(Box.createVerticalStrut(10));
            }
        }
        recentLoansList.revalidate();
        recentLoansList.repaint();
    }

    private GlassPanel createLoanRow(LoanRecord loan) {
        GlassPanel row = new GlassPanel(new BorderLayout(12, 2), 14);
        row.setDrawShadow(false);
        row.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        boolean overdue = loan.getStatus() == LoanRecord.Status.OVERDUE;
        if (overdue) {
            row.setAccentBorderGlow(Theme.ACCENT_DANGER);
        }

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel bookTitle = new JLabel(loan.getBookTitle());
        bookTitle.setFont(Theme.fontSemiBold(13.5f));
        bookTitle.setForeground(Theme.TEXT_PRIMARY);

        JLabel borrower = new JLabel(loan.getBorrowerName() + " (" + loan.getBorrowerId() + ")  •  Due " + loan.getDueDate());
        borrower.setFont(Theme.fontRegular(12f));
        borrower.setForeground(Theme.TEXT_SECONDARY);

        left.add(bookTitle);
        left.add(Box.createVerticalStrut(2));
        left.add(borrower);

        JLabel badge = new JLabel(overdue ? loan.getOverdueDays() + "d Overdue" : "Active") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = overdue ? Theme.ACCENT_DANGER : Theme.ACCENT_PRIMARY;
                g2.setColor(Theme.withAlpha(c, 42));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setFont(Theme.fontSemiBold(11.5f));
        badge.setForeground(overdue ? Theme.ACCENT_DANGER : Theme.ACCENT_PRIMARY);
        badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        row.add(left, BorderLayout.CENTER);
        row.add(badge, BorderLayout.EAST);
        return row;
    }

    /**
     * Custom Java2D horizontal rounded bar chart for book categories.
     */
    private static class CategoryChartPanel extends JPanel {
        private static final Color[] PALETTE = {
                Theme.ACCENT_PRIMARY,
                Theme.ACCENT_SECONDARY,
                Theme.ACCENT_SUCCESS,
                Theme.ACCENT_WARNING,
                new Color(244, 114, 182),
                new Color(96, 165, 250),
                new Color(167, 139, 250),
                new Color(45, 212, 191)
        };

        private Map<String, Integer> data;

        CategoryChartPanel() {
            setOpaque(false);
        }

        void setData(Map<String, Integer> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (data == null || data.isEmpty()) {
                g2.setFont(Theme.fontRegular(13f));
                g2.setColor(Theme.TEXT_MUTED);
                g2.drawString("No books in catalog yet.", 0, 20);
                g2.dispose();
                return;
            }

            int max = 1;
            for (int v : data.values()) {
                if (v > max) max = v;
            }

            int w = getWidth();
            int h = getHeight();
            int count = data.size();
            int rowHeight = Math.min(38, Math.max(24, h / Math.max(1, count)));
            int labelW = 105;
            int valueW = 36;
            int barMaxW = Math.max(40, w - labelW - valueW - 12);

            int y = 6;
            int idx = 0;
            g2.setFont(Theme.fontRegular(12.5f));
            FontMetrics fm = g2.getFontMetrics();

            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                Color barColor = PALETTE[idx % PALETTE.length];
                int val = entry.getValue();

                // Category name
                g2.setColor(Theme.TEXT_SECONDARY);
                int textY = y + (rowHeight - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(entry.getKey(), 0, textY);

                // Track
                int barY = y + (rowHeight - 12) / 2;
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fill(new RoundRectangle2D.Float(labelW, barY, barMaxW, 12, 12, 12));

                // Filled bar
                float fillW = Math.max(12f, (barMaxW * val) / (float) max);
                g2.setColor(barColor);
                g2.fill(new RoundRectangle2D.Float(labelW, barY, fillW, 12, 12, 12));

                // Count
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.drawString(String.valueOf(val), labelW + barMaxW + 10, textY);

                y += rowHeight;
                idx++;
            }

            g2.dispose();
        }
    }
}
