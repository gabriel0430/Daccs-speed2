package bspp;

import model.entity.Book;

import java.io.Serializable;
import java.math.BigDecimal;

/** Une ligne du panier telle qu'affichée au vendeur : un livre et une quantité. */
public class LigneCaddy implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Book livre;
    private final int quantite;

    public LigneCaddy(Book livre, int quantite) {
        this.livre = livre;
        this.quantite = quantite;
    }

    public Book getLivre() { return livre; }
    public int getQuantite() { return quantite; }

    public BigDecimal getSousTotal() {
        return livre.getPrice().multiply(BigDecimal.valueOf(quantite));
    }
}
