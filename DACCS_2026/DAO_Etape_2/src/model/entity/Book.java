package model.entity;

import java.io.Serializable;
import java.math.BigDecimal;

public class Book implements Serializable, Entity {

    private static final long serialVersionUID = 1L;

    private int id;
    private int authorId;
    private int subjectId;
    private String title;
    private String isbn;
    private int pageCount;
    private int stockQuantity;
    private BigDecimal price;
    private int publishYear;

    // Renseignés par BookDAO (jointures) : affichage dans le client Achat
    private String authorName;
    private String subjectName;

    public Book() {
    }

    public Book(int id, int authorId, int subjectId,
                String title, String isbn, int pageCount,
                int stockQuantity, BigDecimal price, int publishYear) {
        this.id = id;
        this.authorId = authorId;
        this.subjectId = subjectId;
        this.title = title;
        this.isbn = isbn;
        this.pageCount = pageCount;
        this.stockQuantity = stockQuantity;
        this.price = price;
        this.publishYear = publishYear;
    }

    public Book(int authorId, int subjectId,
                String title, String isbn, int pageCount,
                int stockQuantity, BigDecimal price, int publishYear) {
        this(0, authorId, subjectId, title, isbn, pageCount,
             stockQuantity, price, publishYear);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getAuthorId() {
        return authorId;
    }

    public void setAuthorId(int authorId) {
        this.authorId = authorId;
    }

    public int getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(int subjectId) {
        this.subjectId = subjectId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public int getPageCount() {
        return pageCount;
    }

    public void setPageCount(int pageCount) {
        this.pageCount = pageCount;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getPublishYear() {
        return publishYear;
    }

    public void setPublishYear(int publishYear) {
        this.publishYear = publishYear;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    @Override
    public String toString() {
        return title + " (" + price + " €)";
    }
}

