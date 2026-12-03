package model.entity;

import java.io.Serializable;

public class CaddyItem implements Serializable, Entity {

    private static final long serialVersionUID = 1L;

    private int id;
    private int caddyId;
    private int bookId;
    private int quantity;

    public CaddyItem() {
    }

    public CaddyItem(int id, int caddyId, int bookId, int quantity) {
        this.id = id;
        this.caddyId = caddyId;
        this.bookId = bookId;
        this.quantity = quantity;
    }

    public CaddyItem(int caddyId, int bookId, int quantity) {
        this(0, caddyId, bookId, quantity);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCaddyId() { return caddyId; }
    public void setCaddyId(int caddyId) { this.caddyId = caddyId; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    @Override
    public String toString() {
        return "CaddyItem " + id + " (livre " + bookId + " x" + quantity + ")";
    }
}
