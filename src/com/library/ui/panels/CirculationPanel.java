package com.library.ui.panels;

import com.library.model.LoanRecord;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Circulation & Loans view for issuing books, tracking due dates, and processing returns.
 */
public class CirculationPanel extends JPanel {
    private final LibraryService service;
    private final Runnable onIssueBook;
    private final Consumer<LoanRecord> onReturnBook;

    private GlassTextField searchField;
    private GlassComboBox<String> statusFilter;
    private JTable table;
    private LoanTableModel tableModel;
    private GlassButton returnBtn;
    private JLabel subtitleLabel;

    public CirculationPanel(
            LibraryService service,
            Runnable onIssueBook,
            Consumer<LoanRecord> onReturnBook) {
        this.service = service;
        this.onIssueBook = onIssueBook;
        this.onReturnBook = onReturnBook;

        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        buildUI();
        refresh();
    }

    private void buildUI() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Circulation Desk");
        title.setFont(Theme.fontTitle(24f));
        title.setForeground(Theme.TEXT_PRIMARY);

        subtitleLabel = new JLabel("Manage active borrows, overdue alerts, and loan history");
        subtitleLabel.setFont(Theme.fontRegular(13.5f));
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitleLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        returnBtn = new GlassButton("Return Selected Book",
                new VectorIcon(VectorIcon.Type.RETURN_ARROW, 15, Theme.TEXT_PRIMARY),
                GlassButton.Variant.SUCCESS);
        returnBtn.addActionListener(e -> getSelectedLoan().ifPresent(onReturnBook));

        GlassButton issueBtn = new GlassButton("Issue Book",
                new VectorIcon(VectorIcon.Type.PLUS, 15, Theme.TEXT_PRIMARY),
                GlassButton.Variant.PRIMARY);
        issueBtn.addActionListener(e -> onIssueBook.run());

        actions.add(returnBtn);
        actions.add(issueBtn);

        header.add(titleBox, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        GlassPanel container = new GlassPanel(new BorderLayout(0, 14));
        container.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel filterBar = new JPanel(new BorderLayout(12, 0));
        filterBar.setOpaque(false);

        searchField = new GlassTextField("Search by borrower name, ID, book title, or loan ID...");
        searchField.setLeadingIcon(new VectorIcon(VectorIcon.Type.SEARCH, 15, Theme.TEXT_MUTED));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        statusFilter = new GlassComboBox<>(new String[]{"Active & Overdue", "All Loans", "Overdue Only", "Returned"});
        statusFilter.setPreferredSize(new Dimension(170, 38));
        statusFilter.addActionListener(e -> applyFilter());

        filterBar.add(searchField, BorderLayout.CENTER);
        filterBar.add(statusFilter, BorderLayout.EAST);
        container.add(filterBar, BorderLayout.NORTH);

        tableModel = new LoanTableModel();
        table = new JTable(tableModel);
        styleTable(table);
        table.getSelectionModel().addListSelectionListener(e -> updateButtonState());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUI(new GlassScrollBarUI());
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        container.add(scroll, BorderLayout.CENTER);

        add(container, BorderLayout.CENTER);
        updateButtonState();
    }

    private void styleTable(JTable t) {
        StatusPillRenderer.styleTable(t, 1, 6, CirculationPanel::loanStatusColor);

        t.getColumnModel().getColumn(0).setPreferredWidth(80);
        t.getColumnModel().getColumn(1).setPreferredWidth(220);
        t.getColumnModel().getColumn(2).setPreferredWidth(150);
        t.getColumnModel().getColumn(3).setPreferredWidth(95);
        t.getColumnModel().getColumn(4).setPreferredWidth(100);
        t.getColumnModel().getColumn(5).setPreferredWidth(100);
        t.getColumnModel().getColumn(6).setPreferredWidth(120);
    }

    public void refresh() {
        applyFilter();
    }

    private void applyFilter() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String mode = (String) statusFilter.getSelectedItem();

        List<LoanRecord> filtered = new ArrayList<>();
        for (LoanRecord loan : service.getAllLoans()) {
            LoanRecord.Status st = loan.getStatus();
            if ("Active & Overdue".equals(mode) && st == LoanRecord.Status.RETURNED) continue;
            if ("Overdue Only".equals(mode) && st != LoanRecord.Status.OVERDUE) continue;
            if ("Returned".equals(mode) && st != LoanRecord.Status.RETURNED) continue;

            if (!q.isEmpty()) {
                boolean match = loan.getBookTitle().toLowerCase(Locale.ROOT).contains(q)
                        || loan.getBorrowerName().toLowerCase(Locale.ROOT).contains(q)
                        || loan.getBorrowerId().toLowerCase(Locale.ROOT).contains(q)
                        || loan.getLoanId().toLowerCase(Locale.ROOT).contains(q);
                if (!match) continue;
            }
            filtered.add(loan);
        }

        tableModel.setLoans(filtered);
        subtitleLabel.setText(service.getActiveBorrowCount() + " active loans  •  "
                + service.getOverdueCount() + " overdue");
        updateButtonState();
    }

    private Optional<LoanRecord> getSelectedLoan() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= tableModel.getRowCount()) {
            return Optional.empty();
        }
        return Optional.of(tableModel.getLoanAt(row));
    }

    private void updateButtonState() {
        Optional<LoanRecord> selected = getSelectedLoan();
        returnBtn.setEnabled(selected.isPresent() && selected.get().getReturnDate() == null);
    }

    private static Color loanStatusColor(String status) {
        if (status.startsWith("Overdue")) {
            return Theme.ACCENT_DANGER;
        }
        if ("Returned".equals(status)) {
            return Theme.ACCENT_SUCCESS;
        }
        return Theme.ACCENT_PRIMARY;
    }

    private static class LoanTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "Loan ID", "Book Title", "Borrower", "Member ID", "Issued", "Due Date", "Status"
        };
        private List<LoanRecord> rows = new ArrayList<>();

        void setLoans(List<LoanRecord> loans) {
            this.rows = new ArrayList<>(loans);
            fireTableDataChanged();
        }

        LoanRecord getLoanAt(int row) {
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
            LoanRecord l = rows.get(rowIndex);
            switch (columnIndex) {
                case 0: return l.getLoanId();
                case 1: return l.getBookTitle();
                case 2: return l.getBorrowerName();
                case 3: return l.getBorrowerId();
                case 4: return l.getIssueDate().toString();
                case 5: return l.getDueDate().toString();
                case 6:
                    if (l.getStatus() == LoanRecord.Status.OVERDUE) {
                        return "Overdue (" + l.getOverdueDays() + "d)";
                    }
                    if (l.getStatus() == LoanRecord.Status.RETURNED) {
                        return "Returned";
                    }
                    return "Active";
                default: return "";
            }
        }
    }
}
