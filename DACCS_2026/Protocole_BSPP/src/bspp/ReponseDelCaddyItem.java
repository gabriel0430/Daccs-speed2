package bspp;

import java.math.BigDecimal;
import java.util.List;

public class ReponseDelCaddyItem extends ReponseCaddy {

    private static final long serialVersionUID = 1L;

    public ReponseDelCaddyItem(boolean ok, String message,
                               List<LigneCaddy> lignes, BigDecimal total) {
        super(ok, message, lignes, total);
    }
}
