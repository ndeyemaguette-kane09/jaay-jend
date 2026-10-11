package sn.agricol.shared.evenement;

import java.time.Instant;
import java.util.UUID;

public record LivraisonDeclaree(UUID commandeId, String reference, UUID producteurId, int nombrePhotos, Instant survenuLe) implements Evenement {

    @Override public String nom() { return "commande.livraison.declaree"; }
}
