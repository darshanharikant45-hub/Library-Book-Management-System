package com.library.service;

import com.library.model.Book;
import com.library.model.LoanRecord;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Central service managing library inventory, book circulation, statistics, and local file persistence.
 */
public class LibraryService {
    public static final String[] CATEGORIES = {
            "Technology",
            "Science",
            "Fiction",
            "Literature",
            "History",
            "Biography",
            "Philosophy",
            "Design"
    };

    private final Path dataDir;
    private final Path booksFile;
    private final Path loansFile;

    private final List<Book> books = new ArrayList<>();
    private final List<LoanRecord> loans = new ArrayList<>();
    private int nextBookNumber = 1001;
    private int nextLoanNumber = 5001;

    public LibraryService() {
        this(Paths.get("data"));
    }

    public LibraryService(Path dataDir) {
        this.dataDir = dataDir;
        this.booksFile = dataDir.resolve("books.db");
        this.loansFile = dataDir.resolve("loans.db");
        loadData();
    }

    public synchronized List<Book> getAllBooks() {
        return Collections.unmodifiableList(new ArrayList<>(books));
    }

    public synchronized List<LoanRecord> getAllLoans() {
        return Collections.unmodifiableList(new ArrayList<>(loans));
    }

    public synchronized List<LoanRecord> getActiveLoans() {
        List<LoanRecord> result = new ArrayList<>();
        for (LoanRecord loan : loans) {
            if (loan.getReturnDate() == null) {
                result.add(loan);
            }
        }
        return result;
    }

    public synchronized List<Book> searchBooks(String query, String categoryFilter, String availabilityFilter) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Book> result = new ArrayList<>();

        for (Book book : books) {
            if (categoryFilter != null && !"All Categories".equals(categoryFilter)
                    && !categoryFilter.equalsIgnoreCase(book.getCategory())) {
                continue;
            }
            if ("Available".equals(availabilityFilter) && !book.isAvailable()) {
                continue;
            }
            if ("Out of Stock".equals(availabilityFilter) && book.isAvailable()) {
                continue;
            }
            if (!q.isEmpty()) {
                boolean matches = book.getTitle().toLowerCase(Locale.ROOT).contains(q)
                        || book.getAuthor().toLowerCase(Locale.ROOT).contains(q)
                        || book.getIsbn().toLowerCase(Locale.ROOT).contains(q)
                        || book.getId().toLowerCase(Locale.ROOT).contains(q)
                        || book.getCategory().toLowerCase(Locale.ROOT).contains(q);
                if (!matches) {
                    continue;
                }
            }
            result.add(book);
        }
        return result;
    }

    public synchronized Optional<Book> findBookById(String bookId) {
        for (Book book : books) {
            if (book.getId().equalsIgnoreCase(bookId)) {
                return Optional.of(book);
            }
        }
        return Optional.empty();
    }

    public synchronized Book addBook(
            String isbn,
            String title,
            String author,
            String category,
            int year,
            int totalCopies,
            String shelfLocation) {
        String id = "LIB-" + (nextBookNumber++);
        Book book = new Book(
                id,
                isbn.trim(),
                title.trim(),
                author.trim(),
                category,
                year,
                totalCopies,
                totalCopies,
                shelfLocation.trim(),
                LocalDate.now());
        books.add(0, book);
        saveData();
        return book;
    }

    public synchronized void updateBook(
            String bookId,
            String isbn,
            String title,
            String author,
            String category,
            int year,
            int newTotalCopies,
            String shelfLocation) {
        Book book = findBookById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));

        int activeBorrowed = book.getBorrowedCopies();
        if (newTotalCopies < activeBorrowed) {
            throw new IllegalArgumentException(
                    "Total copies cannot be less than currently borrowed copies (" + activeBorrowed + ").");
        }

        book.setIsbn(isbn.trim());
        book.setTitle(title.trim());
        book.setAuthor(author.trim());
        book.setCategory(category);
        book.setPublicationYear(year);
        book.setTotalCopies(newTotalCopies);
        book.setAvailableCopies(newTotalCopies - activeBorrowed);
        book.setShelfLocation(shelfLocation.trim());

        for (LoanRecord loan : loans) {
            if (loan.getBookId().equalsIgnoreCase(book.getId())) {
                loan.setBookTitle(book.getTitle());
            }
        }
        saveData();
    }

    public synchronized void deleteBook(String bookId) {
        Book book = findBookById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));

        for (LoanRecord loan : loans) {
            if (loan.getBookId().equalsIgnoreCase(book.getId()) && loan.getReturnDate() == null) {
                throw new IllegalStateException(
                        "Cannot delete \"" + book.getTitle() + "\" while copies are still borrowed.");
            }
        }
        books.remove(book);
        saveData();
    }

    public synchronized LoanRecord issueBook(String bookId, String borrowerName, String borrowerId, int loanDays) {
        Book book = findBookById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));

        if (book.getAvailableCopies() <= 0) {
            throw new IllegalStateException("No copies currently available for \"" + book.getTitle() + "\".");
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        LocalDate today = LocalDate.now();
        LoanRecord record = new LoanRecord(
                "LN-" + (nextLoanNumber++),
                book.getId(),
                book.getTitle(),
                borrowerName.trim(),
                borrowerId.trim(),
                today,
                today.plusDays(Math.max(1, loanDays)),
                null);
        loans.add(0, record);
        saveData();
        return record;
    }

    public synchronized void returnBook(String loanId) {
        LoanRecord target = null;
        for (LoanRecord loan : loans) {
            if (loan.getLoanId().equals(loanId)) {
                target = loan;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Loan record not found: " + loanId);
        }
        if (target.getReturnDate() != null) {
            throw new IllegalStateException("This loan has already been returned.");
        }

        target.setReturnDate(LocalDate.now());
        findBookById(target.getBookId()).ifPresent(book ->
                book.setAvailableCopies(book.getAvailableCopies() + 1));
        saveData();
    }

    public synchronized int getTotalTitles() {
        return books.size();
    }

    public synchronized int getTotalCopies() {
        int sum = 0;
        for (Book b : books) {
            sum += b.getTotalCopies();
        }
        return sum;
    }

    public synchronized int getAvailableCopies() {
        int sum = 0;
        for (Book b : books) {
            sum += b.getAvailableCopies();
        }
        return sum;
    }

    public synchronized int getActiveBorrowCount() {
        int count = 0;
        for (LoanRecord loan : loans) {
            if (loan.getReturnDate() == null) {
                count++;
            }
        }
        return count;
    }

    public synchronized int getOverdueCount() {
        int count = 0;
        for (LoanRecord loan : loans) {
            if (loan.getStatus() == LoanRecord.Status.OVERDUE) {
                count++;
            }
        }
        return count;
    }

    public synchronized Map<String, Integer> getCategoryDistribution() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Book b : books) {
            map.put(b.getCategory(), map.getOrDefault(b.getCategory(), 0) + 1);
        }
        return map;
    }

    private void loadData() {
        boolean hasBooks = Files.exists(booksFile);
        boolean hasLoans = Files.exists(loansFile);

        if (!hasBooks && !hasLoans) {
            seedSampleData();
            saveData();
            return;
        }

        List<Book> loadedBooks = new ArrayList<>();
        List<LoanRecord> loadedLoans = new ArrayList<>();
        int maxBookNum = 1001;
        int maxLoanNum = 5001;

        if (hasBooks) {
            try (BufferedReader reader = Files.newBufferedReader(booksFile, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    try {
                        String[] parts = splitEscaped(line);
                        if (parts.length < 10) continue;
                        String id = unescape(parts[0]);
                        Book book = new Book(
                                id,
                                unescape(parts[1]),
                                unescape(parts[2]),
                                unescape(parts[3]),
                                unescape(parts[4]),
                                Integer.parseInt(parts[5]),
                                Integer.parseInt(parts[6]),
                                Integer.parseInt(parts[7]),
                                unescape(parts[8]),
                                LocalDate.parse(parts[9]));
                        loadedBooks.add(book);
                        maxBookNum = Math.max(maxBookNum, parseNextNumber(id, "LIB-"));
                    } catch (Exception ignored) {
                        // Skip malformed line without dropping remaining records
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load books data from " + booksFile, e);
            }
        }

        if (hasLoans) {
            try (BufferedReader reader = Files.newBufferedReader(loansFile, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    try {
                        String[] parts = splitEscaped(line);
                        if (parts.length < 8) continue;
                        String loanId = unescape(parts[0]);
                        LocalDate returnDate = parts[7].isEmpty() ? null : LocalDate.parse(parts[7]);
                        LoanRecord loan = new LoanRecord(
                                loanId,
                                unescape(parts[1]),
                                unescape(parts[2]),
                                unescape(parts[3]),
                                unescape(parts[4]),
                                LocalDate.parse(parts[5]),
                                LocalDate.parse(parts[6]),
                                returnDate);
                        loadedLoans.add(loan);
                        maxLoanNum = Math.max(maxLoanNum, parseNextNumber(loanId, "LN-"));
                    } catch (Exception ignored) {
                        // Skip malformed line without dropping remaining records
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load loans data from " + loansFile, e);
            }
        }

        books.clear();
        books.addAll(loadedBooks);
        loans.clear();
        loans.addAll(loadedLoans);
        nextBookNumber = maxBookNum;
        nextLoanNumber = maxLoanNum;
    }

    private void saveData() {
        List<String> bookLines = new ArrayList<>(books.size());
        for (Book b : books) {
            bookLines.add(String.join("|",
                    escape(b.getId()),
                    escape(b.getIsbn()),
                    escape(b.getTitle()),
                    escape(b.getAuthor()),
                    escape(b.getCategory()),
                    String.valueOf(b.getPublicationYear()),
                    String.valueOf(b.getTotalCopies()),
                    String.valueOf(b.getAvailableCopies()),
                    escape(b.getShelfLocation()),
                    b.getAddedDate().toString()));
        }

        List<String> loanLines = new ArrayList<>(loans.size());
        for (LoanRecord l : loans) {
            loanLines.add(String.join("|",
                    escape(l.getLoanId()),
                    escape(l.getBookId()),
                    escape(l.getBookTitle()),
                    escape(l.getBorrowerName()),
                    escape(l.getBorrowerId()),
                    l.getIssueDate().toString(),
                    l.getDueDate().toString(),
                    l.getReturnDate() == null ? "" : l.getReturnDate().toString()));
        }

        Path booksTmp = booksFile.resolveSibling(booksFile.getFileName().toString() + ".tmp");
        Path loansTmp = loansFile.resolveSibling(loansFile.getFileName().toString() + ".tmp");
        Path booksBak = booksFile.resolveSibling(booksFile.getFileName().toString() + ".bak");
        boolean movedBooks = false;
        boolean backedUpBooks = false;
        try {
            Files.createDirectories(dataDir);
            writeLines(booksTmp, bookLines);
            writeLines(loansTmp, loanLines);
            if (Files.exists(booksFile)) {
                Files.copy(booksFile, booksBak, StandardCopyOption.REPLACE_EXISTING);
                backedUpBooks = true;
            }
            moveReplacing(booksTmp, booksFile);
            movedBooks = true;
            moveReplacing(loansTmp, loansFile);
            deleteQuietly(booksBak);
        } catch (IOException e) {
            if (movedBooks && backedUpBooks) {
                try {
                    moveReplacing(booksBak, booksFile);
                } catch (IOException restoreErr) {
                    e.addSuppressed(restoreErr);
                }
            }
            deleteQuietly(booksTmp);
            deleteQuietly(loansTmp);
            deleteQuietly(booksBak);
            IllegalStateException failure = new IllegalStateException(
                    "Failed to save library data: " + e.getMessage(), e);
            try {
                loadData();
            } catch (RuntimeException suppressed) {
                failure.addSuppressed(suppressed);
            }
            throw failure;
        }
    }

    private static void writeLines(Path path, List<String> lines) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    private static void moveReplacing(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private static int parseNextNumber(String id, String prefix) {
        if (id != null && id.startsWith(prefix)) {
            try {
                return Integer.parseInt(id.substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
            }
        }
        return 0;
    }

    private void seedSampleData() {
        books.clear();
        loans.clear();
        LocalDate today = LocalDate.now();

        books.add(new Book("LIB-1001", "978-0134685991", "Effective Java", "Joshua Bloch", "Technology", 2018, 5, 3, "A-101", today.minusDays(45)));
        books.add(new Book("LIB-1002", "978-0132350884", "Clean Code", "Robert C. Martin", "Technology", 2008, 4, 3, "A-104", today.minusDays(40)));
        books.add(new Book("LIB-1003", "978-0262033848", "Introduction to Algorithms", "Thomas H. Cormen", "Technology", 2009, 3, 2, "A-110", today.minusDays(38)));
        books.add(new Book("LIB-1004", "978-0385537858", "A Brief History of Time", "Stephen Hawking", "Science", 1988, 4, 4, "B-202", today.minusDays(30)));
        books.add(new Book("LIB-1005", "978-0062316097", "Sapiens: A Brief History of Humankind", "Yuval Noah Harari", "History", 2014, 6, 5, "C-115", today.minusDays(25)));
        books.add(new Book("LIB-1006", "978-0441172719", "Dune", "Frank Herbert", "Fiction", 1965, 3, 2, "D-301", today.minusDays(20)));
        books.add(new Book("LIB-1007", "978-0465050659", "The Design of Everyday Things", "Don Norman", "Design", 2013, 3, 3, "E-108", today.minusDays(18)));
        books.add(new Book("LIB-1008", "978-0812968255", "Meditations", "Marcus Aurelius", "Philosophy", 2002, 2, 2, "F-405", today.minusDays(15)));
        books.add(new Book("LIB-1009", "978-0399590504", "Educated", "Tara Westover", "Biography", 2018, 2, 1, "C-204", today.minusDays(12)));
        books.add(new Book("LIB-1010", "978-0141439518", "Pride and Prejudice", "Jane Austen", "Literature", 1813, 4, 4, "D-112", today.minusDays(10)));
        books.add(new Book("LIB-1011", "978-0345539434", "Cosmos", "Carl Sagan", "Science", 1980, 2, 0, "B-209", today.minusDays(7)));
        books.add(new Book("LIB-1012", "978-0596007126", "Head First Design Patterns", "Eric Freeman", "Technology", 2004, 3, 3, "A-118", today.minusDays(5)));

        nextBookNumber = 1013;

        loans.add(new LoanRecord("LN-5001", "LIB-1001", "Effective Java", "Aarav Sharma", "STU-2041", today.minusDays(6), today.plusDays(8), null));
        loans.add(new LoanRecord("LN-5002", "LIB-1001", "Effective Java", "Maya Lin", "STU-1988", today.minusDays(18), today.minusDays(4), null));
        loans.add(new LoanRecord("LN-5003", "LIB-1002", "Clean Code", "Daniel Brooks", "STU-2104", today.minusDays(3), today.plusDays(11), null));
        loans.add(new LoanRecord("LN-5004", "LIB-1011", "Cosmos", "Elena Rostova", "STU-1765", today.minusDays(20), today.minusDays(6), null));
        loans.add(new LoanRecord("LN-5005", "LIB-1011", "Cosmos", "Rohan Verma", "STU-2219", today.minusDays(5), today.plusDays(9), null));
        loans.add(new LoanRecord("LN-5006", "LIB-1005", "Sapiens: A Brief History of Humankind", "Sophia Patel", "STU-2003", today.minusDays(16), today.minusDays(2), today.minusDays(3)));

        nextLoanNumber = 5007;
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n").replace("\r", "");
    }

    private static String unescape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(i + 1);
                if (next == 'p') {
                    sb.append('|');
                    i++;
                } else if (next == 'n') {
                    sb.append('\n');
                    i++;
                } else if (next == '\\') {
                    sb.append('\\');
                    i++;
                } else {
                    sb.append(c);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String[] splitEscaped(String line) {
        return line.split("\\|", -1);
    }
}
