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
import java.time.LocalDate;

/**
 * Rounded glassmorphic modal dialog for adding or editing a book record.
 */
public class BookFormDialog extends JDialog {
    private final LibraryService service;
    private final Book existingBook;
    private boolean saved = false;

    private GlassTextField titleField;
    private GlassTextField authorField;
    private GlassTextField isbnField;
    private GlassComboBox<String> categoryBox;
    private GlassTextField yearField;
    private GlassTextField copiesField;
    private GlassTextField shelfField;
    private JLabel validationLabel;

    public BookFormDialog(JFrame owner, LibraryService service, Book existingBook) {
        super(owner, true);
        this.service = service;
        this.existingBook = existingBook;

        setUndecorated(true);
        setBackground(new Color(18, 26, 52));
        setSize(520, 520);
        setLocationRelativeTo(owner);

        buildUI();
        DialogHelper.applyRoundedShape(this);
    }

    private void buildUI() {
        GlassPanel root = new GlassPanel(new BorderLayout(0, 16), 24);
        root.setOpaque(true);
        root.setBackground(new Color(18, 26, 52));
        root.setGlassTint(new Color(24, 34, 66), new Color(15, 22, 44));
        root.setAccentBorderGlow(Theme.ACCENT_PRIMARY);
        root.setShadowSize(0);
        root.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel titleLbl = new JLabel(existingBook == null ? "Add New Book" : "Edit Book — " + existingBook.getId());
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

        // Form fields
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        titleField = new GlassTextField("e.g. Designing Data-Intensive Applications");
        authorField = new GlassTextField("e.g. Martin Kleppmann");
        isbnField = new GlassTextField("e.g. 978-1449373320");
        categoryBox = new GlassComboBox<>(LibraryService.CATEGORIES);
        yearField = new GlassTextField("e.g. 2017");
        copiesField = new GlassTextField("e.g. 4");
        shelfField = new GlassTextField("e.g. A-102");

        if (existingBook != null) {
            titleField.setText(existingBook.getTitle());
            authorField.setText(existingBook.getAuthor());
            isbnField.setText(existingBook.getIsbn());
            categoryBox.setSelectedItem(existingBook.getCategory());
            yearField.setText(String.valueOf(existingBook.getPublicationYear()));
            copiesField.setText(String.valueOf(existingBook.getTotalCopies()));
            shelfField.setText(existingBook.getShelfLocation());
        } else {
            yearField.setText("2024");
            copiesField.setText("3");
            shelfField.setText("A-101");
        }

        form.add(DialogHelper.labeledField("Book Title *", titleField));
        form.add(Box.createVerticalStrut(12));
        form.add(DialogHelper.labeledField("Author *", authorField));
        form.add(Box.createVerticalStrut(12));

        JPanel row2 = new JPanel(new GridLayout(1, 2, 12, 0));
        row2.setOpaque(false);
        row2.add(DialogHelper.labeledField("ISBN *", isbnField));
        row2.add(DialogHelper.labeledField("Category", categoryBox));
        form.add(row2);
        form.add(Box.createVerticalStrut(12));

        JPanel row3 = new JPanel(new GridLayout(1, 3, 12, 0));
        row3.setOpaque(false);
        row3.add(DialogHelper.labeledField("Pub. Year", yearField));
        row3.add(DialogHelper.labeledField("Total Copies *", copiesField));
        row3.add(DialogHelper.labeledField("Shelf Location", shelfField));
        form.add(row3);

        validationLabel = new JLabel(" ");
        validationLabel.setFont(Theme.fontRegular(12f));
        validationLabel.setForeground(Theme.ACCENT_DANGER);
        validationLabel.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 2));
        form.add(validationLabel);

        root.add(form, BorderLayout.CENTER);

        // Footer buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        GlassButton cancelBtn = new GlassButton("Cancel", GlassButton.Variant.SECONDARY);
        cancelBtn.addActionListener(e -> dispose());

        GlassButton saveBtn = new GlassButton(
                existingBook == null ? "Add to Catalog" : "Save Changes",
                new VectorIcon(VectorIcon.Type.CHECK, 14, Theme.TEXT_PRIMARY),
                GlassButton.Variant.PRIMARY);
        saveBtn.addActionListener(e -> handleSave());

        footer.add(cancelBtn);
        footer.add(saveBtn);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void handleSave() {
        String title = titleField.getText().trim();
        String author = authorField.getText().trim();
        String isbn = isbnField.getText().trim();
        String category = (String) categoryBox.getSelectedItem();
        String shelf = shelfField.getText().trim();

        if (title.isEmpty() || author.isEmpty() || isbn.isEmpty()) {
            validationLabel.setText("Title, Author, and ISBN are required.");
            return;
        }

        int year;
        int copies;
        try {
            year = Integer.parseInt(yearField.getText().trim());
            int maxYear = LocalDate.now().getYear() + 1;
            if (year < 1000 || year > maxYear) {
                validationLabel.setText("Publication year must be between 1000 and " + maxYear + ".");
                return;
            }
            copies = Integer.parseInt(copiesField.getText().trim());
            if (copies < 1) {
                validationLabel.setText("Total copies must be at least 1.");
                return;
            }
        } catch (NumberFormatException ex) {
            validationLabel.setText("Publication year and copies must be valid numbers.");
            return;
        }

        try {
            if (existingBook == null) {
                service.addBook(isbn, title, author, category, year, copies, shelf.isEmpty() ? "General" : shelf);
            } else {
                service.updateBook(existingBook.getId(), isbn, title, author, category, year, copies,
                        shelf.isEmpty() ? "General" : shelf);
            }
            saved = true;
            dispose();
        } catch (Exception ex) {
            validationLabel.setText(ex.getMessage());
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
