package bspp;

/** DEL_CADDY_ITEM : id du livre et quantité à retirer (+ id du client, voir RequeteAddCaddyItem). */
public class RequeteDelCaddyItem implements Requete {

    private static final long serialVersionUID = 1L;

    private final int idClient;
    private final int idLivre;
    private final int quantite;

    public RequeteDelCaddyItem(int idClient, int idLivre, int quantite) {
        this.idClient = idClient;
        this.idLivre = idLivre;
        this.quantite = quantite;
    }

    public int getIdClient() { return idClient; }
    public int getIdLivre() { return idLivre; }
    public int getQuantite() { return quantite; }
}
