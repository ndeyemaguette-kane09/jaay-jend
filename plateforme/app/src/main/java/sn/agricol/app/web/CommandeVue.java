package sn.agricol.app.web;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import sn.agricol.commande.Commande;

public record CommandeVue(Commande commande, String produit, String lieuLivraison, String lieuEnlevement,
                          String producteur, String telephoneProducteur, String acheteur,
                          String telephoneAcheteur, String transporteur, String fenetreDebut,
                          String fenetreFin) {

    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter
            .ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE).withZone(ZoneId.of("Africa/Dakar"));

    public String deProduit() {
        String initiale = produit.substring(0, 1).toLowerCase(Locale.FRANCE);
        return ("aeiouyhéèêàâîïôû".contains(initiale) ? "d'" : "de ") + produit;
    }

    public String titre() {
        return commande.quantite() + " " + deProduit();
    }

    public String livreeLe() {
        return commande.livreeLe() == null ? "" : DATE_HEURE.format(commande.livreeLe());
    }
}
