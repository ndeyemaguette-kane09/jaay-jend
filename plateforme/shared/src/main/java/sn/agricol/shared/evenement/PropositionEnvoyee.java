package sn.agricol.shared.evenement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PropositionEnvoyee(UUID propositionId, String code, UUID producteurId, UUID besoinId, UUID offreId, Instant survenuLe) implements Evenement {

    @Override public String nom() { return "commande.proposition.envoyee"; }
}
