package sn.agricol.shared.evenement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OffreDeclaree(UUID offreId, UUID producteurId, String filiere,
                            BigDecimal quantiteKg, BigDecimal prixParKg, String canal, Instant survenuLe)
        implements Evenement {

    @Override public String nom() { return "marche.offre.declaree"; }
}
