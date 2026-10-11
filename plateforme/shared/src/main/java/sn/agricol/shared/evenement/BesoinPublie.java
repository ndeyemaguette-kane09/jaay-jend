package sn.agricol.shared.evenement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BesoinPublie(UUID besoinId, UUID acheteurId, String filiere,
                           BigDecimal quantiteKg, BigDecimal prixCibleParKg, Instant survenuLe)
        implements Evenement {

    @Override public String nom() { return "marche.besoin.publie"; }
}
