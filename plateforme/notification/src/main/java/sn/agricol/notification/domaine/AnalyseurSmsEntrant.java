package sn.agricol.notification.domaine;

import java.math.BigDecimal;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Texte;
import sn.agricol.shared.UniteTerrain;

public class AnalyseurSmsEntrant {

    public CommandeSms analyser(String texteRecu) {
        if (texteRecu == null || texteRecu.isBlank()) {
            return new CommandeSms.NonComprise(texteRecu, "message vide");
        }
        String[] mots = Texte.normaliser(texteRecu).split(" ");
        String verbe = mots[0];

        try {
            return switch (verbe) {
                case "offre" -> declaration(mots, true);
                case "besoin" -> declaration(mots, false);
                case "oui" -> reponse(mots, true);
                case "non" -> reponse(mots, false);
                case "prix" -> consultationPrix(mots);
                case "demandes", "demande", "besoins" -> consultationDemandes(mots);
                case "vendre", "vends", "vend" -> venteSurDemande(mots);
                case "aide", "info" -> new CommandeSms.DemanderAide();
                default -> new CommandeSms.NonComprise(texteRecu,
                        "commande inconnue : " + verbe);
            };
        } catch (IllegalArgumentException e) {
            return new CommandeSms.NonComprise(texteRecu, e.getMessage());
        }
    }

    private CommandeSms declaration(String[] mots, boolean offre) {
        if (mots.length < 5) {
            throw new IllegalArgumentException(
                    "format attendu : " + (offre ? "OFFRE" : "BESOIN") + " <produit> <quantite> <unite> <prix>");
        }
        Filiere filiere = Filiere.depuisSaisie(mots[1]);
        BigDecimal quantiteSaisie = nombre(mots[2]);
        UniteTerrain unite = UniteTerrain.depuisSaisie(mots[3]);
        BigDecimal prix = nombre(mots[4]);
        Kilogrammes quantite = Kilogrammes.depuis(quantiteSaisie, unite);

        return offre
                ? new CommandeSms.DeclarerOffre(filiere, quantite, unite, quantiteSaisie, prix)
                : new CommandeSms.PublierBesoin(filiere, quantite, unite, quantiteSaisie, prix);
    }

    private CommandeSms reponse(String[] mots, boolean accepte) {
        if (mots.length < 2) throw new IllegalArgumentException("code de proposition manquant");
        return new CommandeSms.Repondre(mots[1].toUpperCase(), accepte);
    }

    private CommandeSms consultationPrix(String[] mots) {
        if (mots.length < 2) throw new IllegalArgumentException("format attendu : PRIX <produit>");
        return new CommandeSms.ConsulterPrix(Filiere.depuisSaisie(mots[1]));
    }

    private CommandeSms consultationDemandes(String[] mots) {
        Filiere filiere = null;
        int page = 1;
        for (int i = 1; i < mots.length; i++) {
            if (mots[i].matches("[0-9]+")) {
                page = Math.max(1, Integer.parseInt(mots[i]));
            } else {
                filiere = Filiere.depuisSaisie(mots[i]);
            }
        }
        return new CommandeSms.ConsulterDemandes(filiere, page);
    }

    private CommandeSms venteSurDemande(String[] mots) {
        if (mots.length == 2) {
            return new CommandeSms.VendreSurDemande(mots[1].toUpperCase(), null, null, null, null);
        }
        if (mots.length < 5) {
            throw new IllegalArgumentException("format attendu : VENDRE <code> ou VENDRE <code> <quantite> <unite> <prix>");
        }
        BigDecimal quantiteSaisie = nombre(mots[2]);
        UniteTerrain unite = UniteTerrain.depuisSaisie(mots[3]);
        return new CommandeSms.VendreSurDemande(mots[1].toUpperCase(), Kilogrammes.depuis(quantiteSaisie, unite),
                unite, quantiteSaisie, nombre(mots[4]));
    }

    private BigDecimal nombre(String saisie) {
        String nettoye = saisie.replace(",", ".").replaceAll("[^0-9.]", "");
        if (nettoye.isEmpty()) throw new IllegalArgumentException("nombre attendu, reçu : " + saisie);
        BigDecimal valeur = new BigDecimal(nettoye);
        if (valeur.signum() <= 0) throw new IllegalArgumentException("nombre positif attendu");
        return valeur;
    }
}
