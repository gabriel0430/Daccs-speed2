package bspp;

/** PAY_CADDY : id du client. */
public class RequetePayCaddy implements Requete {

    private static final long serialVersionUID = 1L;

    private final int idClient;

    public RequetePayCaddy(int idClient) {
        this.idClient = idClient;
    }

    public int getIdClient() { return idClient; }
}
