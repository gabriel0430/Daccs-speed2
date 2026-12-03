package bspp;

import java.math.BigDecimal;

public class ReponsePayCaddy extends ReponseBase {

    private static final long serialVersionUID = 1L;

    private final BigDecimal montant;

    public ReponsePayCaddy(boolean ok, String message, BigDecimal montant) {
        super(ok, message);
        this.montant = montant;
    }

    public BigDecimal getMontant() { return montant; }
}
