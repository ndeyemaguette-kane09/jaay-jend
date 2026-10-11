package sn.agricol.shared.evenement;

import java.time.Instant;
import java.util.UUID;

public record SmsDemande(UUID demandeId, String destinataire, String texte, Instant survenuLe) implements Evenement {

    public static final String NOM = "sms.a-envoyer";

    @Override public String nom() { return NOM; }
}
