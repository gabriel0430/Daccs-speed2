package bspp;

/** Réponse à une requête invalide ou inconnue, ou à une erreur interne du serveur. */
public class ReponseErreur extends ReponseBase {

    private static final long serialVersionUID = 1L;

    public ReponseErreur(String message) {
        super(false, message);
    }
}
