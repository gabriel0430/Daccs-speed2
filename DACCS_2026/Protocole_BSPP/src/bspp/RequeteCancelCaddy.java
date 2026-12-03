package bspp;

/** CANCEL_CADDY : id du client. */
public class RequeteCancelCaddy implements Requete {

    private static final long serialVersionUID = 1L;

    private final int idClient;

    public RequeteCancelCaddy(int idClient) {
        this.idClient = idClient;
    }

    public int getIdClient() { return idClient; }
}
