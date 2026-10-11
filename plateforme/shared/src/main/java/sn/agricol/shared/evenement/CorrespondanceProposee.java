package sn.agricol.shared.evenement;

import java.time.Instant;
import java.util.UUID;

public record CorrespondanceProposee(UUID besoinId, UUID offreId, String codeProposition,
                                     int score, Instant survenuLe) implements Evenement {

    @Override public String nom() { return "marche.correspondance.proposee"; }
}
