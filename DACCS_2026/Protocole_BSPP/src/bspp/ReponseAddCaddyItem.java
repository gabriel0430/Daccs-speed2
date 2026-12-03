package bspp;

import java.math.BigDecimal;
import java.util.List;

/** Oui, ou non (stock insuffisant...), avec le panier à jour. */
public class ReponseAddCaddyItem extends ReponseCaddy {

    private static final long serialVersionUID = 1L;

    public ReponseAddCaddyItem(boolean ok, String message,
                               List<LigneCaddy> lignes, BigDecimal total) {
        super(ok, message, lignes, total);
    }
}
