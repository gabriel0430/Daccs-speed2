package model.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Caddy implements Serializable, Entity {

    private static final long serialVersionUID = 1L;

    private int id;
    private int clientId;
    private LocalDateTime date;
    private BigDecimal amount;
    private boolean payed;

    public Caddy() {
    }

    public Caddy(int id, int clientId, LocalDateTime date,
                 BigDecimal amount, boolean payed) {
        this.id = id;
        this.clientId = clientId;
        this.date = date;
        this.amount = amount;
        this.payed = payed;
    }

    // Nouveau panier : date posée par la BD, montant 0, non payé
    public Caddy(int clientId) {
        this(0, clientId, null, BigDecimal.ZERO, false);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public boolean isPayed() { return payed; }
    public void setPayed(boolean payed) { this.payed = payed; }

    @Override
    public String toString() {
        return "Caddy " + id + " (client " + clientId + ", " + amount
                + " €, " + (payed ? "payé" : "non payé") + ")";
    }
}
