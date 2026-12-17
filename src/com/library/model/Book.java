package com.library.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Represents a book title in the library catalog along with copy counts and shelf metadata.
 */
public class Book {
    private String id;
    private String isbn;
    private String title;
    private String author;
    private String category;
    private int publicationYear;
    private int totalCopies;
    private int availableCopies;
    private String shelfLocation;
    private LocalDate addedDate;

    public Book(
            String id,
            String isbn,
            String title,
            String author,
            String category,
            int publicationYear,
            int totalCopies,
            int availableCopies,
            String shelfLocation,
            LocalDate addedDate) {
        this.id = id;
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.category = category;
        this.publicationYear = publicationYear;
        this.totalCopies = Math.max(1, totalCopies);
        this.availableCopies = Math.max(0, Math.min(availableCopies, this.totalCopies));
        this.shelfLocation = shelfLocation;
        this.addedDate = addedDate != null ? addedDate : LocalDate.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(int publicationYear) {
        this.publicationYear = publicationYear;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(int totalCopies) {
        this.totalCopies = Math.max(1, totalCopies);
        if (this.availableCopies > this.totalCopies) {
            this.availableCopies = this.totalCopies;
        }
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public void setAvailableCopies(int availableCopies) {
        this.availableCopies = Math.max(0, Math.min(availableCopies, this.totalCopies));
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public void setShelfLocation(String shelfLocation) {
        this.shelfLocation = shelfLocation;
    }

    public LocalDate getAddedDate() {
        return addedDate;
    }

    public void setAddedDate(LocalDate addedDate) {
        this.addedDate = addedDate;
    }

    public int getBorrowedCopies() {
        return totalCopies - availableCopies;
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    public String getAvailabilityStatus() {
        if (availableCopies == 0) {
            return "Out of Stock";
        }
        if (availableCopies == 1 && totalCopies > 1) {
            return "Low Stock";
        }
        return "Available";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Book)) return false;
        Book book = (Book) o;
        return Objects.equals(id, book.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return title + " — " + author + " (" + id + ")";
    }
}
