package com.library.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Represents a book borrowing transaction (active, overdue, or returned).
 */
public class LoanRecord {
    public enum Status {
        ACTIVE,
        OVERDUE,
        RETURNED
    }

    private String loanId;
    private String bookId;
    private String bookTitle;
    private String borrowerName;
    private String borrowerId;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private LocalDate returnDate;

    public LoanRecord(
            String loanId,
            String bookId,
            String bookTitle,
            String borrowerName,
            String borrowerId,
            LocalDate issueDate,
            LocalDate dueDate,
            LocalDate returnDate) {
        this.loanId = loanId;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.borrowerName = borrowerName;
        this.borrowerId = borrowerId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
    }

    public String getLoanId() {
        return loanId;
    }

    public String getBookId() {
        return bookId;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }

    public String getBorrowerName() {
        return borrowerName;
    }

    public String getBorrowerId() {
        return borrowerId;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public Status getStatus() {
        if (returnDate != null) {
            return Status.RETURNED;
        }
        if (LocalDate.now().isAfter(dueDate)) {
            return Status.OVERDUE;
        }
        return Status.ACTIVE;
    }

    public long getOverdueDays() {
        if (returnDate != null) {
            return 0;
        }
        long diff = ChronoUnit.DAYS.between(dueDate, LocalDate.now());
        return Math.max(0, diff);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LoanRecord)) return false;
        LoanRecord that = (LoanRecord) o;
        return Objects.equals(loanId, that.loanId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(loanId);
    }
}
