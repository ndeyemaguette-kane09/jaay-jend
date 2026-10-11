package sn.agricol.shared.evenement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReceptionConstatee(UUID commandeId, String reference, BigDecimal poidsConformeKg, BigDecimal poidsRebuteKg, BigDecimal montantDu, BigDecimal tauxConformite, Instant survenuLe) implements Evenement {

    @Override public String nom() { return "commande.reception.constatee"; }
}
