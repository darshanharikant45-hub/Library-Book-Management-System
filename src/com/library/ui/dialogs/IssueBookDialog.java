package com.library.ui.dialogs;

import com.library.model.Book;
import com.library.service.LibraryService;
import com.library.ui.components.GlassButton;
import com.library.ui.components.GlassComboBox;
import com.library.ui.components.GlassPanel;
import com.library.ui.components.GlassTextField;
import com.library.ui.components.VectorIcon;
import com.library.ui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Rounded glassmorphic modal dialog for issuing an available book to a borrower.
 */
public class IssueBookDialog extends JDialog {
    private final LibraryService service;
    private boolean issued = false;

    private GlassComboBox<Book> bookBox;
    private GlassTextField borrowerNameField;
    private GlassTextField borrowerIdField;
    private GlassTextField loanDaysField;
    private JLabel validationLabel;

    public IssueBookDialog(JFrame owner, LibraryService service, Book preselected) {
        super(owner, true);
        this.service = service;

        setUndecorated(true);
        setBackground(new Color(18, 26, 52));
        setSize(480, 405);
        setLocationRelativeTo(owner);

        buildUI(preselected);
        DialogHelper.applyRoundedShape(this);
    }

    private void buildUI(Book preselected) {
        GlassPanel root = new GlassPanel(new BorderLayout(0, 16), 24);
        root.setOpaque(true);
        root.setBackground(new Color(18, 26, 52));
        root.setGlassTint(new Color(24, 34, 66), new Color(15, 22, 44));
        root.setAccentBorderGlow(Theme.ACCENT_SUCCESS);
        root.setShadowSize(0);
        root.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel titleLbl = new JLabel("Issue Book");
        titleLbl.setFont(Theme.fontTitle(20f));
        titleLbl.setForeground(Theme.TEXT_PRIMARY);

        GlassButton closeBtn = new GlassButton("",
                new VectorIcon(VectorIcon.Type.CLOSE, 14, Theme.TEXT_SECONDARY),
                GlassButton.Variant.GHOST);
        closeBtn.setPreferredSize(new Dimension(34, 34));
        closeBtn.addActionListener(e -> dispose());

        header.add(titleLbl, BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        List<Book> available = new ArrayList<>();
        for (Book b : service.getAllBooks()) {
            if (b.isAvailable()) {
                available.add(b);
            }
        }

        bookBox = new GlassComboBox<>(available.toArray(new Book[0]));
        if (preselected != null && preselected.isAvailable()) {
            bookBox.setSelectedItem(preselected);
        }

        borrowerNameField = new GlassTextField("e.g. Priya Nair");
        borrowerIdField = new GlassTextField("e.g. STU-2310");
        loanDaysField = new GlassTextField("14");
        loanDaysField.setText("14");

        form.add(DialogHelper.labeledField("Select Available Book *", bookBox));
        form.add(Box.createVerticalStrut(12));
        form.add(DialogHelper.labeledField("Borrower Full Name *", borrowerNameField));
        form.add(Box.createVerticalStrut(12));

        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0));
        row.setOpaque(false);
        row.add(DialogHelper.labeledField("Member / Student ID *", borrowerIdField));
        row.add(DialogHelper.labeledField("Loan Duration (Days)", loanDaysField));
        form.add(row);

        validationLabel = new JLabel(available.isEmpty() ? "No books are currently available to issue." : " ");
        validationLabel.setFont(Theme.fontRegular(12f));
        validationLabel.setForeground(Theme.ACCENT_DANGER);
        validationLabel.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 2));
        form.add(validationLabel);

        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        GlassButton cancelBtn = new GlassButton("Cancel", GlassButton.Variant.SECONDARY);
        cancelBtn.addActionListener(e -> dispose());

        GlassButton issueBtn = new GlassButton("Confirm Issue",
                new VectorIcon(VectorIcon.Type.CHECK, 14, Theme.TEXT_PRIMARY),
                GlassButton.Variant.SUCCESS);
        issueBtn.setEnabled(!available.isEmpty());
        issueBtn.addActionListener(e -> handleIssue());

        footer.add(cancelBtn);
        footer.add(issueBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void handleIssue() {
        Book selected = (Book) bookBox.getSelectedItem();
        String name = borrowerNameField.getText().trim();
        String memberId = borrowerIdField.getText().trim();

        if (selected == null) {
            validationLabel.setText("Please select a book.");
            return;
        }
        if (name.isEmpty() || memberId.isEmpty()) {
            validationLabel.setText("Borrower name and Member ID are required.");
            return;
        }

        int days;
        try {
            days = Integer.parseInt(loanDaysField.getText().trim());
            if (days < 1 || days > 90) {
                validationLabel.setText("Loan duration must be between 1 and 90 days.");
                return;
            }
        } catch (NumberFormatException ex) {
            validationLabel.setText("Loan duration must be a valid number.");
            return;
        }

        try {
            service.issueBook(selected.getId(), name, memberId, days);
            issued = true;
            dispose();
        } catch (Exception ex) {
            validationLabel.setText(ex.getMessage());
        }
    }

    public boolean isIssued() {
        return issued;
    }
}
