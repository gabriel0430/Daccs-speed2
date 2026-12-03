package bspp;

import java.io.Serializable;

/** Une réponse BSPP : succès ou échec, avec un message lisible. */
public interface Reponse extends Serializable {
    boolean isOk();
    String getMessage();
}
