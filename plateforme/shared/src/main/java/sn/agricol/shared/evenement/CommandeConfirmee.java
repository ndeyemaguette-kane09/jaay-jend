package sn.agricol.shared.evenement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CommandeConfirmee(UUID commandeId, String reference, UUID acheteurId, UUID producteurId, UUID offreId, BigDecimal quantiteKg, BigDecimal montant, Instant survenuLe) implements Evenement {

    @Override public String nom() { return "commande.confirmee"; }
}
