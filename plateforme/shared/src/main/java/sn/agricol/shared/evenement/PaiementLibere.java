package sn.agricol.shared.evenement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaiementLibere(UUID commandeId, String reference, UUID producteurId, BigDecimal montantDu, BigDecimal tauxConformite, Instant survenuLe) implements Evenement {

    @Override public String nom() { return "commande.paiement.libere"; }
}
