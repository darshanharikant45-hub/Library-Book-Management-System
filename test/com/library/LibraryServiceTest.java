package com.library;

import com.library.model.Book;
import com.library.model.LoanRecord;
import com.library.service.LibraryService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Dependency-free unit tests for LibraryService persistence, circulation, and edge cases.
 */
public class LibraryServiceTest {
    public static void main(String[] args) throws Exception {
        testSeedAndCleanFiles();
        testCrudIssueReturnAndCaseInsensitiveId();
        testEscapeRoundTrip();
        testCorruptLineDoesNotDropRemainingRecords();
        testMissingBooksDbPreservesLoansDb();
        testSaveFailureThrowsAndKeepsMemoryConsistent();
        testReadOnlyLoansDbKeepsBooksDbUnchanged();
        System.out.println("All 7 LibraryServiceTest checks passed.");
    }

    private static void testSeedAndCleanFiles() throws IOException {
        Path dir = Files.createTempDirectory("auralib-seed-");
        try {
            LibraryService service = new LibraryService(dir);
            assertEquals(12, service.getTotalTitles(), "initial seeded titles");
            assertEquals(6, service.getAllLoans().size(), "initial seeded loans");
            assertTrue(Files.exists(dir.resolve("books.db")), "books.db created");
            assertTrue(Files.exists(dir.resolve("loans.db")), "loans.db created");
            assertFalse(Files.exists(dir.resolve("books.db.tmp")), "no leftover books tmp");
            assertFalse(Files.exists(dir.resolve("loans.db.tmp")), "no leftover loans tmp");
        } finally {
            deleteRecursive(dir);
        }
    }

    private static void testCrudIssueReturnAndCaseInsensitiveId() throws IOException {
        Path dir = Files.createTempDirectory("auralib-crud-");
        try {
            LibraryService service = new LibraryService(dir);
            Book book = service.addBook("978-0000000001", "Domain Driven Design", "Eric Evans",
                    "Technology", 2003, 2, "A-99");
            assertEquals(2, book.getAvailableCopies(), "new book available copies");

            LoanRecord loan = service.issueBook(book.getId(), "Alice", "STU-1", 14);
            assertEquals(1, service.findBookById(book.getId()).get().getAvailableCopies(), "copies after issue");

            String lowerId = book.getId().toLowerCase(Locale.ROOT);
            assertThrows(IllegalStateException.class, () -> service.deleteBook(lowerId),
                    "lowercase delete blocked while borrowed");

            assertThrows(IllegalArgumentException.class,
                    () -> service.updateBook(lowerId, "978-0000000001", "DDD Revised", "Eric Evans",
                            "Technology", 2004, 0, "A-99"),
                    "cannot reduce total copies below borrowed count");

            service.updateBook(lowerId, "978-0000000001", "DDD Revised", "Eric Evans",
                    "Technology", 2004, 3, "A-99");
            LoanRecord updatedLoan = service.getAllLoans().stream()
                    .filter(l -> l.getLoanId().equals(loan.getLoanId()))
                    .findFirst()
                    .get();
            assertEquals("DDD Revised", updatedLoan.getBookTitle(), "loan title updated with lowercase id");

            service.returnBook(loan.getLoanId());
            assertEquals(3, service.findBookById(book.getId()).get().getAvailableCopies(), "copies after return");

            service.deleteBook(lowerId);
            assertFalse(service.findBookById(book.getId()).isPresent(), "book deleted after return");
        } finally {
            deleteRecursive(dir);
        }
    }

    private static void testEscapeRoundTrip() throws IOException {
        Path dir = Files.createTempDirectory("auralib-escape-");
        try {
            LibraryService service = new LibraryService(dir);
            String trickyTitle = "Pipes | Backslashes \\ and \\p";
            String trickyAuthor = "Line1\nLine2 | Author\\";
            Book added = service.addBook("978-111", trickyTitle, trickyAuthor, "Design", 2020, 1, "S|1\\A");

            LibraryService reloaded = new LibraryService(dir);
            Book loaded = reloaded.findBookById(added.getId()).get();
            assertEquals(trickyTitle, loaded.getTitle(), "title round-trip");
            assertEquals(trickyAuthor, loaded.getAuthor(), "author round-trip");
            assertEquals("S|1\\A", loaded.getShelfLocation(), "shelf round-trip");
        } finally {
            deleteRecursive(dir);
        }
    }

    private static void testCorruptLineDoesNotDropRemainingRecords() throws IOException {
        Path dir = Files.createTempDirectory("auralib-corrupt-");
        try {
            Files.write(dir.resolve("books.db"), Arrays.asList(
                    "LIB-1001|111|Book One|Author A|Technology|2020|3|3|A-1|" + LocalDate.now(),
                    "LIB-BAD|222|Corrupt Year|Author B|Technology|NOT_A_YEAR|3|3|A-2|" + LocalDate.now(),
                    "LIB-1002|333|Book Two|Author C|Science|2021|2|2|B-1|" + LocalDate.now()
            ), StandardCharsets.UTF_8);
            Files.write(dir.resolve("loans.db"), Arrays.asList(
                    "LN-5001|LIB-1001|Book One|Bob|STU-1|2026-12-01|2026-12-15|",
                    "LN-BAD|LIB-1001|Book One|Bad Date|STU-2|NOT_A_DATE|2026-12-15|",
                    "LN-5002|LIB-1002|Book Two|Carol|STU-3|2026-12-02|2026-12-16|"
            ), StandardCharsets.UTF_8);

            LibraryService service = new LibraryService(dir);
            assertEquals(2, service.getTotalTitles(), "valid books preserved around bad line");
            assertEquals(2, service.getAllLoans().size(), "valid loans preserved around bad line");
            assertTrue(service.findBookById("LIB-1002").isPresent(), "book after bad line kept");
        } finally {
            deleteRecursive(dir);
        }
    }

    private static void testMissingBooksDbPreservesLoansDb() throws IOException {
        Path dir = Files.createTempDirectory("auralib-missing-books-");
        try {
            List<String> realLoans = Arrays.asList(
                    "LN-9001|LIB-9999|Real Loaned Book|Real Patron|PAT-42|2026-12-01|2026-12-20|"
            );
            Files.write(dir.resolve("loans.db"), realLoans, StandardCharsets.UTF_8);

            LibraryService service = new LibraryService(dir);
            assertEquals(0, service.getTotalTitles(), "missing books.db does not seed sample books over loans");
            assertEquals(1, service.getAllLoans().size(), "existing loans.db preserved");
            assertEquals("LN-9001", service.getAllLoans().get(0).getLoanId(), "real loan intact");
        } finally {
            deleteRecursive(dir);
        }
    }

    private static void testSaveFailureThrowsAndKeepsMemoryConsistent() throws IOException {
        Path dir = Files.createTempDirectory("auralib-save-fail-");
        try {
            LibraryService service = new LibraryService(dir);
            int beforeCount = service.getTotalTitles();

            // Mark books.db read-only so replacing it fails with IOException while keeping disk data intact
            Path booksPath = dir.resolve("books.db");
            assertTrue(booksPath.toFile().setReadOnly(), "marked books.db read-only");
            try {
                assertThrows(IllegalStateException.class,
                        () -> service.addBook("978-999", "Should Fail", "Author", "Science", 2022, 1, "C-1"),
                        "save failure surfaces exception");
                assertEquals(beforeCount, service.getTotalTitles(), "memory rolled back on save failure");
            } finally {
                booksPath.toFile().setWritable(true);
            }
        } finally {
            deleteRecursive(dir);
        }
    }

    private static void testReadOnlyLoansDbKeepsBooksDbUnchanged() throws IOException {
        Path dir = Files.createTempDirectory("auralib-loans-ro-");
        try {
            LibraryService service = new LibraryService(dir);
            Book target = service.findBookById("LIB-1001").get();
            int beforeAvailable = target.getAvailableCopies();
            int beforeLoans = service.getAllLoans().size();

            Path loansPath = dir.resolve("loans.db");
            assertTrue(loansPath.toFile().setReadOnly(), "marked loans.db read-only");
            try {
                assertThrows(IllegalStateException.class,
                        () -> service.issueBook("LIB-1001", "Bob", "STU-999", 7),
                        "issue fails when loans.db is read-only");
                assertEquals(beforeAvailable, service.findBookById("LIB-1001").get().getAvailableCopies(),
                        "in-memory copy count restored");
                assertEquals(beforeLoans, service.getAllLoans().size(), "in-memory loan count restored");

                LibraryService reloaded = new LibraryService(dir);
                assertEquals(beforeAvailable, reloaded.findBookById("LIB-1001").get().getAvailableCopies(),
                        "on-disk books.db copy count unchanged");
                assertEquals(beforeLoans, reloaded.getAllLoans().size(),
                        "on-disk loans.db count unchanged");
            } finally {
                loansPath.toFile().setWritable(true);
            }
        } finally {
            deleteRecursive(dir);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("Expected true: " + msg);
    }

    private static void assertFalse(boolean cond, String msg) {
        if (cond) throw new AssertionError("Expected false: " + msg);
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError(msg + " — expected <" + expected + "> but got <" + actual + ">");
        }
    }

    private static void assertThrows(Class<? extends Throwable> type, Runnable action, String msg) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) return;
            throw new AssertionError(msg + " — wrong exception: " + t, t);
        }
        throw new AssertionError(msg + " — expected " + type.getSimpleName() + " to be thrown");
    }

    private static void deleteRecursive(Path root) throws IOException {
        if (!Files.exists(root)) return;
        Files.walk(root)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
    }
}
