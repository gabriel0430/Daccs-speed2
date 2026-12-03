package bspp;

/** Numéro du client (existant ou créé), ou erreur. */
public class ReponseClient extends ReponseBase {

    private static final long serialVersionUID = 1L;

    private final int numeroClient;
    private final boolean dejaExistant;

    public ReponseClient(boolean ok, String message,
                         int numeroClient, boolean dejaExistant) {
        super(ok, message);
        this.numeroClient = numeroClient;
        this.dejaExistant = dejaExistant;
    }

    public int getNumeroClient() { return numeroClient; }

    /** true si le client existait déjà en base (son numéro a été retrouvé). */
    public boolean isDejaExistant() { return dejaExistant; }
}
