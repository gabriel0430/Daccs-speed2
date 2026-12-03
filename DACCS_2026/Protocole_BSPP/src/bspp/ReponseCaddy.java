package bspp;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Réponse portant le contenu à jour du panier (ADD_CADDY_ITEM, DEL_CADDY_ITEM). */
public abstract class ReponseCaddy extends ReponseBase {

    private static final long serialVersionUID = 1L;

    private final ArrayList<LigneCaddy> lignes;
    private final BigDecimal total;

    protected ReponseCaddy(boolean ok, String message,
                           List<LigneCaddy> lignes, BigDecimal total) {
        super(ok, message);
        this.lignes = new ArrayList<>(lignes);
        this.total = total;
    }

    public List<LigneCaddy> getLignes() { return lignes; }
    public BigDecimal getTotal() { return total; }
}
