package bspp;

/**
 * ADD_CADDY_ITEM : id du livre et quantité.
 * L'id du client est ajouté : le serveur est un serveur de REQUÊTES, il ne garde
 * aucun état entre deux requêtes et doit donc savoir de quel panier il s'agit.
 */
public class RequeteAddCaddyItem implements Requete {

    private static final long serialVersionUID = 1L;

    private final int idClient;
    private final int idLivre;
    private final int quantite;

    public RequeteAddCaddyItem(int idClient, int idLivre, int quantite) {
        this.idClient = idClient;
        this.idLivre = idLivre;
        this.quantite = quantite;
    }

    public int getIdClient() { return idClient; }
    public int getIdLivre() { return idLivre; }
    public int getQuantite() { return quantite; }
}
