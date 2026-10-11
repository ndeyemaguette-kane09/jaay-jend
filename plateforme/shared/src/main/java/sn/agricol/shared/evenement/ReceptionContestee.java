package sn.agricol.shared.evenement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReceptionContestee(UUID commandeId, String reference, String motif, Instant survenuLe) implements Evenement {

    @Override public String nom() { return "commande.reception.contestee"; }
}
