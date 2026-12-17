package com.library.ui;

import com.library.model.Book;
import com.library.model.LoanRecord;
import com.library.service.LibraryService;
import com.library.ui.components.GlassButton;
import com.library.ui.components.GlassPanel;
import com.library.ui.components.ToastNotification;
import com.library.ui.components.VectorIcon;
import com.library.ui.dialogs.BookFormDialog;
import com.library.ui.dialogs.IssueBookDialog;
import com.library.ui.panels.AnimatedBackdropPanel;
import com.library.ui.panels.CatalogPanel;
import com.library.ui.panels.CirculationPanel;
import com.library.ui.panels.DashboardPanel;
import com.library.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Point;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Main application window with frameless rounded corners, animated glassmorphism
 * backdrop, draggable title bar, sidebar navigation, and toast notifications.
 */
public class MainFrame extends JFrame {
    private static final String VIEW_DASHBOARD = "dashboard";
    private static final String VIEW_CATALOG = "catalog";
    private static final String VIEW_CIRCULATION = "circulation";

    private final LibraryService service;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);

    private DashboardPanel dashboardPanel;
    private CatalogPanel catalogPanel;
    private CirculationPanel circulationPanel;

    private GlassButton navDashboard;
    private GlassButton navCatalog;
    private GlassButton navCirculation;
    private JLabel sidebarStatsLabel;

    private Point dragOffset;
    private boolean maximized = false;

    public MainFrame(LibraryService service) {
        this.service = service;
        setTitle("AuraLib — Library Book Management System");
        setUndecorated(true);
        setSize(1240, 780);
        setMinimumSize(new Dimension(1020, 660));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        buildUI();
        applyWindowShape();

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyWindowShape();
            }
        });
    }

    private void applyWindowShape() {
        try {
            if (maximized) {
                setShape(null);
            } else {
                setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(),
                        Theme.RADIUS_WINDOW, Theme.RADIUS_WINDOW));
            }
        } catch (UnsupportedOperationException ignored) {
        }
    }

    private void buildUI() {
        AnimatedBackdropPanel backdrop = new AnimatedBackdropPanel();
        backdrop.setLayout(new BorderLayout(0, 0));

        // Top draggable window chrome
        JPanel titleBar = createTitleBar();
        backdrop.add(titleBar, BorderLayout.NORTH);

        // Main workspace: Sidebar + Content
        JPanel workspace = new JPanel(new BorderLayout(20, 0));
        workspace.setOpaque(false);
        workspace.setBorder(BorderFactory.createEmptyBorder(6, 22, 22, 22));

        workspace.add(createSidebar(), BorderLayout.WEST);

        dashboardPanel = new DashboardPanel(
                service,
                this::openAddBookDialog,
                () -> openIssueBookDialog(null),
                () -> switchView(VIEW_CATALOG));

        catalogPanel = new CatalogPanel(
                service,
                this::openAddBookDialog,
                this::openEditBookDialog,
                this::handleDeleteBooks,
                this::openIssueBookDialog);

        circulationPanel = new CirculationPanel(
                service,
                () -> openIssueBookDialog(null),
                this::handleReturnBook);

        contentCards.setOpaque(false);
        contentCards.add(dashboardPanel, VIEW_DASHBOARD);
        contentCards.add(catalogPanel, VIEW_CATALOG);
        contentCards.add(circulationPanel, VIEW_CIRCULATION);

        workspace.add(contentCards, BorderLayout.CENTER);
        backdrop.add(workspace, BorderLayout.CENTER);

        setContentPane(backdrop);
        switchView(VIEW_DASHBOARD);
        updateSidebarStats();
    }

    private JPanel createTitleBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(0, 44));
        bar.setBorder(BorderFactory.createEmptyBorder(8, 22, 4, 16));

        JLabel title = new JLabel("AuraLib  •  Library Management Suite");
        title.setFont(Theme.fontSemiBold(12.5f));
        title.setForeground(Theme.TEXT_MUTED);
        bar.add(title, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        controls.setOpaque(false);

        GlassButton minBtn = new GlassButton("",
                new VectorIcon(VectorIcon.Type.MINIMIZE, 13, Theme.TEXT_SECONDARY),
                GlassButton.Variant.GHOST);
        minBtn.setPreferredSize(new Dimension(32, 28));
        minBtn.addActionListener(e -> setState(Frame.ICONIFIED));

        GlassButton maxBtn = new GlassButton("",
                new VectorIcon(VectorIcon.Type.MAXIMIZE, 12, Theme.TEXT_SECONDARY),
                GlassButton.Variant.GHOST);
        maxBtn.setPreferredSize(new Dimension(32, 28));
        maxBtn.addActionListener(e -> toggleMaximize());

        GlassButton closeBtn = new GlassButton("",
                new VectorIcon(VectorIcon.Type.CLOSE, 12, Theme.TEXT_PRIMARY),
                GlassButton.Variant.DANGER);
        closeBtn.setPreferredSize(new Dimension(32, 28));
        closeBtn.addActionListener(e -> System.exit(0));

        controls.add(minBtn);
        controls.add(maxBtn);
        controls.add(closeBtn);
        bar.add(controls, BorderLayout.EAST);

        MouseAdapter dragger = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragOffset = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (maximized || dragOffset == null) return;
                Point loc = getLocation();
                setLocation(loc.x + e.getX() - dragOffset.x, loc.y + e.getY() - dragOffset.y);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    toggleMaximize();
                }
            }
        };
        bar.addMouseListener(dragger);
        bar.addMouseMotionListener(dragger);

        return bar;
    }

    private void toggleMaximize() {
        maximized = !maximized;
        if (maximized) {
            setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
        } else {
            setExtendedState(JFrame.NORMAL);
            setSize(1240, 780);
            setLocationRelativeTo(null);
        }
        applyWindowShape();
    }

    private GlassPanel createSidebar() {
        GlassPanel sidebar = new GlassPanel(new BorderLayout(0, 20), 22);
        sidebar.setPreferredSize(new Dimension(238, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 16, 20, 16));

        // Brand block
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);

        GlassPanel logoBadge = new GlassPanel(new BorderLayout(), 14);
        logoBadge.setDrawShadow(false);
        logoBadge.setPreferredSize(new Dimension(42, 42));
        logoBadge.setGlassTint(Theme.withAlpha(Theme.ACCENT_PRIMARY, 160), Theme.withAlpha(Theme.ACCENT_SECONDARY, 160));
        JLabel logoIcon = new JLabel(new VectorIcon(VectorIcon.Type.SPARKLE, 20, Color.WHITE));
        logoIcon.setHorizontalAlignment(SwingConstants.CENTER);
        logoBadge.add(logoIcon, BorderLayout.CENTER);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel brandName = new JLabel("AuraLib");
        brandName.setFont(Theme.fontTitle(19f));
        brandName.setForeground(Theme.TEXT_PRIMARY);
        JLabel brandSub = new JLabel("Glass Edition");
        brandSub.setFont(Theme.fontRegular(11.5f));
        brandSub.setForeground(Theme.ACCENT_PRIMARY);
        brandText.add(brandName);
        brandText.add(brandSub);

        brand.add(logoBadge);
        brand.add(brandText);
        sidebar.add(brand, BorderLayout.NORTH);

        // Navigation items
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        navDashboard = createNavButton("Dashboard", VectorIcon.Type.DASHBOARD, VIEW_DASHBOARD);
        navCatalog = createNavButton("Book Catalog", VectorIcon.Type.BOOK, VIEW_CATALOG);
        navCirculation = createNavButton("Circulation", VectorIcon.Type.CIRCULATION, VIEW_CIRCULATION);

        navList.add(navDashboard);
        navList.add(Box.createVerticalStrut(8));
        navList.add(navCatalog);
        navList.add(Box.createVerticalStrut(8));
        navList.add(navCirculation);
        navList.add(Box.createVerticalGlue());

        sidebar.add(navList, BorderLayout.CENTER);

        // Bottom quick status glass pill
        GlassPanel footerCard = new GlassPanel(new BorderLayout(0, 4), 16);
        footerCard.setDrawShadow(false);
        footerCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JLabel footerTitle = new JLabel("Library Status");
        footerTitle.setFont(Theme.fontSemiBold(12f));
        footerTitle.setForeground(Theme.TEXT_PRIMARY);

        sidebarStatsLabel = new JLabel("0 titles • 0 active loans");
        sidebarStatsLabel.setFont(Theme.fontRegular(11.5f));
        sidebarStatsLabel.setForeground(Theme.TEXT_SECONDARY);

        footerCard.add(footerTitle, BorderLayout.NORTH);
        footerCard.add(sidebarStatsLabel, BorderLayout.CENTER);
        sidebar.add(footerCard, BorderLayout.SOUTH);

        return sidebar;
    }

    private GlassButton createNavButton(String text, VectorIcon.Type iconType, String targetView) {
        GlassButton btn = new GlassButton(text,
                new VectorIcon(iconType, 16, Theme.TEXT_PRIMARY),
                GlassButton.Variant.GHOST);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setPreferredSize(new Dimension(200, 44));
        btn.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        btn.addActionListener(e -> switchView(targetView));
        return btn;
    }

    private void switchView(String view) {
        cardLayout.show(contentCards, view);
        navDashboard.setActive(VIEW_DASHBOARD.equals(view));
        navCatalog.setActive(VIEW_CATALOG.equals(view));
        navCirculation.setActive(VIEW_CIRCULATION.equals(view));
        refreshAll();
    }

    private void refreshAll() {
        dashboardPanel.refresh();
        catalogPanel.refresh();
        circulationPanel.refresh();
        updateSidebarStats();
    }

    private void updateSidebarStats() {
        sidebarStatsLabel.setText(service.getTotalTitles() + " titles  •  "
                + service.getActiveBorrowCount() + " active loans");
    }

    private void openAddBookDialog() {
        BookFormDialog dialog = new BookFormDialog(this, service, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshAll();
            ToastNotification.show(getLayeredPane(), "New book added to catalog", false);
        }
    }

    private void openEditBookDialog(Book book) {
        BookFormDialog dialog = new BookFormDialog(this, service, book);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshAll();
            ToastNotification.show(getLayeredPane(), "Book details updated", false);
        }
    }

    private void handleDeleteBooks(List<Book> books) {
        if (books == null || books.isEmpty()) {
            return;
        }
        List<String> ids = new ArrayList<>(books.size());
        for (Book book : books) {
            ids.add(book.getId());
        }
        int activeLoans = service.countActiveLoansForBooks(ids);
        String prompt;
        if (activeLoans > 0) {
            prompt = books.size() == 1
                    ? "\"" + books.get(0).getTitle() + "\" currently has " + activeLoans
                            + " active loan(s).\nDelete it anyway and clear its active loan(s)?"
                    : books.size() + " selected books include " + activeLoans
                            + " active loan(s).\nDelete them anyway and clear those active loan(s)?";
        } else {
            prompt = books.size() == 1
                    ? "Delete \"" + books.get(0).getTitle() + "\" (" + books.get(0).getId() + ") from the catalog?"
                    : "Delete " + books.size() + " selected books from the catalog?";
        }
        int choice = JOptionPane.showConfirmDialog(
                this,
                prompt,
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            int removed = service.deleteBooks(ids, true);
            catalogPanel.clearCheckedSelection();
            refreshAll();
            String msg = removed == 1
                    ? "Book removed from catalog"
                    : removed + " books removed from catalog";
            ToastNotification.show(getLayeredPane(), msg, false);
        } catch (Exception ex) {
            ToastNotification.show(getLayeredPane(), ex.getMessage(), true);
        }
    }

    private void openIssueBookDialog(Book preselected) {
        IssueBookDialog dialog = new IssueBookDialog(this, service, preselected);
        dialog.setVisible(true);
        if (dialog.isIssued()) {
            refreshAll();
            ToastNotification.show(getLayeredPane(), "Book issued successfully", false);
        }
    }

    private void handleReturnBook(LoanRecord loan) {
        try {
            service.returnBook(loan.getLoanId());
            refreshAll();
            ToastNotification.show(getLayeredPane(), "Book marked as returned", false);
        } catch (Exception ex) {
            ToastNotification.show(getLayeredPane(), ex.getMessage(), true);
        }
    }
}
