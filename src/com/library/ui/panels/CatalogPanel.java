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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Full-featured Book Catalog view with live search, category/availability filtering,
 * and glassmorphic table with CRUD + Quick Issue actions.
 */
public class CatalogPanel extends JPanel {
    private final LibraryService service;
    private final Runnable onAddBook;
    private final Consumer<Book> onEditBook;
    private final Consumer<Book> onDeleteBook;
    private final Consumer<Book> onIssueBook;

    private GlassTextField searchField;
    private GlassComboBox<String> categoryBox;
    private GlassComboBox<String> availabilityBox;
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
            Consumer<Book> onDeleteBook,
            Consumer<Book> onIssueBook) {
        this.service = service;
        this.onAddBook = onAddBook;
        this.onEditBook = onEditBook;
        this.onDeleteBook = onDeleteBook;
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
        deleteBtn.addActionListener(e -> getSelectedBook().ifPresent(onDeleteBook));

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

        dropdowns.add(categoryBox);
        dropdowns.add(availabilityBox);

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
                if (e.getClickCount() == 2) {
                    getSelectedBook().ifPresent(onEditBook);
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
        StatusPillRenderer.styleTable(t, 6, CatalogPanel::statusColor);

        t.getColumnModel().getColumn(0).setPreferredWidth(85);
        t.getColumnModel().getColumn(1).setPreferredWidth(230);
        t.getColumnModel().getColumn(2).setPreferredWidth(155);
        t.getColumnModel().getColumn(3).setPreferredWidth(105);
        t.getColumnModel().getColumn(4).setPreferredWidth(75);
        t.getColumnModel().getColumn(5).setPreferredWidth(80);
        t.getColumnModel().getColumn(6).setPreferredWidth(115);
    }

    public void refresh() {
        applyFilter();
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

    private Optional<Book> getSelectedBook() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= tableModel.getRowCount()) {
            return Optional.empty();
        }
        return Optional.of(tableModel.getBookAt(row));
    }

    private void updateActionStates() {
        Optional<Book> selected = getSelectedBook();
        boolean hasSelection = selected.isPresent();
        editBtn.setEnabled(hasSelection);
        deleteBtn.setEnabled(hasSelection);
        issueBtn.setEnabled(hasSelection && selected.get().isAvailable());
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

    private static class BookTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "ID", "Title", "Author", "Category", "Shelf", "Copies", "Status"
        };
        private List<Book> rows = new ArrayList<>();

        void setBooks(List<Book> books) {
            this.rows = new ArrayList<>(books);
            fireTableDataChanged();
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
        public Object getValueAt(int rowIndex, int columnIndex) {
            Book b = rows.get(rowIndex);
            switch (columnIndex) {
                case 0: return b.getId();
                case 1: return b.getTitle();
                case 2: return b.getAuthor();
                case 3: return b.getCategory();
                case 4: return b.getShelfLocation();
                case 5: return b.getAvailableCopies() + " / " + b.getTotalCopies();
                case 6: return b.getAvailabilityStatus();
                default: return "";
            }
        }
    }
}
