package bspp;

/** Partie commune à toutes les réponses : ok/ko + message. */
public abstract class ReponseBase implements Reponse {

    private static final long serialVersionUID = 1L;

    private final boolean ok;
    private final String message;

    protected ReponseBase(boolean ok, String message) {
        this.ok = ok;
        this.message = message;
    }

    @Override
    public boolean isOk() { return ok; }

    @Override
    public String getMessage() { return message; }
}
