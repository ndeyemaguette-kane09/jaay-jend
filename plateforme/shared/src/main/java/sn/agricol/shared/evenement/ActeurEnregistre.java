package sn.agricol.shared.evenement;

import java.time.Instant;
import java.util.UUID;

public record ActeurEnregistre(UUID acteurId, String role, String telephone, Instant survenuLe)
        implements Evenement {

    @Override public String nom() { return "acteur.enregistre"; }
}
