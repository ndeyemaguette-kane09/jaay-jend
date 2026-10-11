package sn.agricol.shared.evenement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CommandeAnnulee(UUID commandeId, String reference, UUID producteurId, String motif, boolean penalisee, Instant survenuLe) implements Evenement {

    @Override public String nom() { return "commande.annulee"; }
}
