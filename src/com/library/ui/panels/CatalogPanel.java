package com.library.ui.panels;

import com.library.model.Book;
import com.library.service.LibraryService;
import com.library.ui.components.GlassButton;
import com.library.ui.components.GlassComboBox;
import com.library.ui.components.GlassPanel;
import com.library.ui.components.GlassScrollBarUI;
import com.library.ui.components.GlassTextField;
import com.library.ui.components.StatusPillRenderer;
import com.library.ui.components.VectorIcon;
import com.library.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Full-featured Book Catalog view with live search, category/availability filtering,
 * and glassmorphic table with CRUD + Quick Issue actions.
 */
public class CatalogPanel extends JPanel {
    private final LibraryService service;
    private final Runnable onAddBook;
    private final Consumer<Book> onEditBook;
    private final Consumer<List<Book>> onDeleteBooks;
    private final Consumer<Book> onIssueBook;

    private GlassTextField searchField;
    private GlassComboBox<String> categoryBox;
    private GlassComboBox<String> availabilityBox;
    private GlassButton selectAllBtn;
    private JTable table;
    private BookTableModel tableModel;
    private JLabel countLabel;

    private GlassButton editBtn;
    private GlassButton deleteBtn;
    private GlassButton issueBtn;

    public CatalogPanel(
            LibraryService service,
            Runnable onAddBook,
            Consumer<Book> onEditBook,
            Consumer<List<Book>> onDeleteBooks,
            Consumer<Book> onIssueBook) {
        this.service = service;
        this.onAddBook = onAddBook;
        this.onEditBook = onEditBook;
        this.onDeleteBooks = onDeleteBooks;
        this.onIssueBook = onIssueBook;

        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        buildUI();
        refresh();
    }

    private void buildUI() {
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Book Catalog");
        title.setFont(Theme.fontTitle(24f));
        title.setForeground(Theme.TEXT_PRIMARY);

        countLabel = new JLabel("Showing 0 books");
        countLabel.setFont(Theme.fontRegular(13.5f));
        countLabel.setForeground(Theme.TEXT_SECONDARY);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(countLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        issueBtn = new GlassButton("Issue Selected",
                new VectorIcon(VectorIcon.Type.CIRCULATION, 15, Theme.TEXT_PRIMARY),
                GlassButton.Variant.SUCCESS);
        issueBtn.addActionListener(e -> getSelectedBook().ifPresent(onIssueBook));

        editBtn = new GlassButton("Edit",
                new VectorIcon(VectorIcon.Type.EDIT, 15, Theme.TEXT_PRIMARY),
                GlassButton.Variant.SECONDARY);
        editBtn.addActionListener(e -> getSelectedBook().ifPresent(onEditBook));

        deleteBtn = new GlassButton("Delete",
                new VectorIcon(VectorIcon.Type.TRASH, 15, Theme.TEXT_PRIMARY),
                GlassButton.Variant.DANGER);
        deleteBtn.addActionListener(e -> {
            List<Book> targets = getTargetBooksForDelete();
            if (!targets.isEmpty()) {
                onDeleteBooks.accept(targets);
            }
        });

        GlassButton addBtn = new GlassButton("Add Book",
                new VectorIcon(VectorIcon.Type.PLUS, 15, Theme.TEXT_PRIMARY),
                GlassButton.Variant.PRIMARY);
        addBtn.addActionListener(e -> onAddBook.run());

        actions.add(issueBtn);
        actions.add(editBtn);
        actions.add(deleteBtn);
        actions.add(addBtn);

        header.add(titleBox, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Filter bar + Table inside a GlassPanel
        GlassPanel container = new GlassPanel(new BorderLayout(0, 14));
        container.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel filterBar = new JPanel(new BorderLayout(12, 0));
        filterBar.setOpaque(false);

        searchField = new GlassTextField("Search by title, author, ISBN, or ID...");
        searchField.setLeadingIcon(new VectorIcon(VectorIcon.Type.SEARCH, 15, Theme.TEXT_MUTED));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        JPanel dropdowns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        dropdowns.setOpaque(false);

        String[] categories = new String[LibraryService.CATEGORIES.length + 1];
        categories[0] = "All Categories";
        System.arraycopy(LibraryService.CATEGORIES, 0, categories, 1, LibraryService.CATEGORIES.length);
        categoryBox = new GlassComboBox<>(categories);
        categoryBox.setPreferredSize(new Dimension(165, 38));
        categoryBox.addActionListener(e -> applyFilter());

        availabilityBox = new GlassComboBox<>(new String[]{"All Status", "Available", "Out of Stock"});
        availabilityBox.setPreferredSize(new Dimension(145, 38));
        availabilityBox.addActionListener(e -> applyFilter());

        selectAllBtn = new GlassButton("Select All", GlassButton.Variant.SECONDARY);
        selectAllBtn.setPreferredSize(new Dimension(112, 38));
        selectAllBtn.addActionListener(e -> toggleSelectAllVisible());

        dropdowns.add(categoryBox);
        dropdowns.add(availabilityBox);
        dropdowns.add(selectAllBtn);

        filterBar.add(searchField, BorderLayout.CENTER);
        filterBar.add(dropdowns, BorderLayout.EAST);
        container.add(filterBar, BorderLayout.NORTH);

        // Table
        tableModel = new BookTableModel();
        table = new JTable(tableModel);
        styleTable(table);

        table.getSelectionModel().addListSelectionListener(e -> updateActionStates());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 0) {
                    tableModel.toggleChecked(row);
                    updateActionStates();
                    return;
                }
                if (e.getClickCount() == 2 && row >= 0) {
                    getSelectedBook().ifPresent(onEditBook);
                }
            }
        });
        JTableHeader tableHeader = table.getTableHeader();
        tableHeader.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (table.columnAtPoint(e.getPoint()) == 0) {
                    toggleSelectAllVisible();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUI(new GlassScrollBarUI());
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        container.add(scroll, BorderLayout.CENTER);

        add(container, BorderLayout.CENTER);
        updateActionStates();
    }

    private void styleTable(JTable t) {
        StatusPillRenderer.styleTable(t, 2, 7, CatalogPanel::statusColor);
        t.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        CheckBoxRenderer checkRenderer = new CheckBoxRenderer(() -> tableModel.areAllVisibleChecked());
        t.getColumnModel().getColumn(0).setCellRenderer(checkRenderer);
        t.getColumnModel().getColumn(0).setHeaderRenderer(checkRenderer);
        t.getColumnModel().getColumn(0).setMinWidth(40);
        t.getColumnModel().getColumn(0).setMaxWidth(44);
        t.getColumnModel().getColumn(0).setPreferredWidth(42);

        t.getColumnModel().getColumn(1).setPreferredWidth(85);
        t.getColumnModel().getColumn(2).setPreferredWidth(220);
        t.getColumnModel().getColumn(3).setPreferredWidth(150);
        t.getColumnModel().getColumn(4).setPreferredWidth(105);
        t.getColumnModel().getColumn(5).setPreferredWidth(75);
        t.getColumnModel().getColumn(6).setPreferredWidth(80);
        t.getColumnModel().getColumn(7).setPreferredWidth(115);
    }

    public void refresh() {
        tableModel.retainValidIds(service.getAllBooks());
        applyFilter();
    }

    public void clearCheckedSelection() {
        tableModel.clearChecked();
        updateActionStates();
    }

    private void applyFilter() {
        String q = searchField.getText();
        String cat = (String) categoryBox.getSelectedItem();
        String avail = (String) availabilityBox.getSelectedItem();
        List<Book> filtered = service.searchBooks(q, cat, avail);
        tableModel.setBooks(filtered);
        countLabel.setText("Showing " + filtered.size() + " of " + service.getTotalTitles() + " titles");
        updateActionStates();
    }

    private void toggleSelectAllVisible() {
        if (tableModel.getRowCount() == 0) {
            return;
        }
        if (tableModel.areAllVisibleChecked()) {
            tableModel.uncheckVisible();
        } else {
            tableModel.checkAllVisible();
        }
        updateActionStates();
    }

    private Optional<Book> getSelectedBook() {
        if (table.getSelectedRowCount() != 1) {
            return Optional.empty();
        }
        int row = table.getSelectedRow();
        if (row < 0 || row >= tableModel.getRowCount()) {
            return Optional.empty();
        }
        return Optional.of(tableModel.getBookAt(row));
    }

    private List<Book> getTargetBooksForDelete() {
        Set<String> checkedIds = tableModel.getCheckedBookIds();
        if (!checkedIds.isEmpty()) {
            List<Book> checked = new ArrayList<>();
            for (String id : checkedIds) {
                service.findBookById(id).ifPresent(checked::add);
            }
            return checked;
        }
        List<Book> selected = new ArrayList<>();
        for (int row : table.getSelectedRows()) {
            if (row >= 0 && row < tableModel.getRowCount()) {
                selected.add(tableModel.getBookAt(row));
            }
        }
        return selected;
    }

    private void updateActionStates() {
        int checkedCount = tableModel.getCheckedBookIds().size();
        int selectedRowCount = table.getSelectedRowCount();
        boolean blockSingleActions = checkedCount > 0 || selectedRowCount > 1;
        Optional<Book> single = blockSingleActions ? Optional.empty() : getSelectedBook();

        editBtn.setEnabled(single.isPresent());
        issueBtn.setEnabled(single.isPresent() && single.get().isAvailable());

        int deleteCount = checkedCount > 0 ? checkedCount : selectedRowCount;
        deleteBtn.setEnabled(deleteCount > 0);
        deleteBtn.setText(deleteCount > 1 ? "Delete (" + deleteCount + ")" : "Delete");

        boolean hasVisible = tableModel.getRowCount() > 0;
        selectAllBtn.setEnabled(hasVisible);
        selectAllBtn.setText(hasVisible && tableModel.areAllVisibleChecked() ? "Clear All" : "Select All");
        table.getTableHeader().repaint();
    }

    private static Color statusColor(String status) {
        if ("Available".equals(status)) {
            return Theme.ACCENT_SUCCESS;
        }
        if ("Low Stock".equals(status)) {
            return Theme.ACCENT_WARNING;
        }
        return Theme.ACCENT_DANGER;
    }

    private static class CheckBoxRenderer extends JLabel implements TableCellRenderer {
        private final java.util.function.BooleanSupplier headerChecked;
        private boolean checked;
        private boolean rowSelected;

        CheckBoxRenderer(java.util.function.BooleanSupplier headerChecked) {
            this.headerChecked = headerChecked;
            setHorizontalAlignment(SwingConstants.CENTER);
            setOpaque(false);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            if (row < 0) {
                checked = headerChecked.getAsBoolean();
                rowSelected = false;
                return this;
            }
            checked = Boolean.TRUE.equals(value);
            rowSelected = isSelected;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (rowSelected) {
                g.setColor(new Color(56, 189, 248, 52));
                g.fillRect(0, 0, getWidth(), getHeight());
            }
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int boxSize = 16;
            int x = (getWidth() - boxSize) / 2;
            int y = (getHeight() - boxSize) / 2;
            RoundRectangle2D.Float box = new RoundRectangle2D.Float(x, y, boxSize, boxSize, 5, 5);

            if (checked) {
                g2.setColor(Theme.ACCENT_PRIMARY);
                g2.fill(box);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                GeneralPath check = new GeneralPath();
                check.moveTo(x + 3.8f, y + 8.2f);
                check.lineTo(x + 6.8f, y + 11.4f);
                check.lineTo(x + 12.2f, y + 4.8f);
                g2.draw(check);
            } else {
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fill(box);
                g2.setColor(new Color(255, 255, 255, 95));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(box);
            }
            g2.dispose();
        }
    }

    private static class BookTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "\u2610", "ID", "Title", "Author", "Category", "Shelf", "Copies", "Status"
        };
        private List<Book> rows = new ArrayList<>();
        private final Set<String> checkedBookIds = new LinkedHashSet<>();

        void setBooks(List<Book> visibleBooks) {
            this.rows = new ArrayList<>(visibleBooks);
            fireTableDataChanged();
        }

        void retainValidIds(List<Book> allBooks) {
            Set<String> validIds = new LinkedHashSet<>();
            for (Book b : allBooks) {
                validIds.add(b.getId());
            }
            checkedBookIds.retainAll(validIds);
        }

        void toggleChecked(int row) {
            if (row < 0 || row >= rows.size()) return;
            String id = rows.get(row).getId();
            if (!checkedBookIds.remove(id)) {
                checkedBookIds.add(id);
            }
            fireTableCellUpdated(row, 0);
        }

        void checkAllVisible() {
            for (Book b : rows) {
                checkedBookIds.add(b.getId());
            }
            fireTableDataChanged();
        }

        void uncheckVisible() {
            for (Book b : rows) {
                checkedBookIds.remove(b.getId());
            }
            fireTableDataChanged();
        }

        void clearChecked() {
            checkedBookIds.clear();
            fireTableDataChanged();
        }

        boolean areAllVisibleChecked() {
            if (rows.isEmpty()) return false;
            for (Book b : rows) {
                if (!checkedBookIds.contains(b.getId())) {
                    return false;
                }
            }
            return true;
        }

        Set<String> getCheckedBookIds() {
            return new LinkedHashSet<>(checkedBookIds);
        }

        Book getBookAt(int row) {
            return rows.get(row);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 0 ? Boolean.class : String.class;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Book b = rows.get(rowIndex);
            switch (columnIndex) {
                case 0: return checkedBookIds.contains(b.getId());
                case 1: return b.getId();
                case 2: return b.getTitle();
                case 3: return b.getAuthor();
                case 4: return b.getCategory();
                case 5: return b.getShelfLocation();
                case 6: return b.getAvailableCopies() + " / " + b.getTotalCopies();
                case 7: return b.getAvailabilityStatus();
                default: return "";
            }
        }
    }
}
