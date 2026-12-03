package bspp;

/** CLIENT : nom, prénom, et client nouveau ou pas. */
public class RequeteClient implements Requete {

    private static final long serialVersionUID = 1L;

    private final String nom;
    private final String prenom;
    private final boolean nouveau;

    public RequeteClient(String nom, String prenom, boolean nouveau) {
        this.nom = nom;
        this.prenom = prenom;
        this.nouveau = nouveau;
    }

    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public boolean isNouveau() { return nouveau; }
}
