package sn.agricol.notification.domaine;

import java.math.BigDecimal;
import java.util.List;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.UniteTerrain;

public class RedacteurMessages {

    public static final int LONGUEUR_MAXIMALE = TexteSms.LONGUEUR_MAXIMALE;

    public String aide() {
        return tronquer("Commandes : OFFRE <produit> <qte> <unite> <prix> / DEMANDES [produit] / PRIX [produit] / "
                + "VENDRE <code> / OUI ou NON <code>. Ex : OFFRE OIGNON 100 SAC50 9000");
    }

    public static final int DEMANDES_PAR_ENVOI = 5;

    public record DemandeResumee(String code, String produit, String quantite, String prixParKg, String lieu,
                                 String avantLe) {}

    public List<String> demandes(List<DemandeResumee> demandes, String produitFiltre, int page) {
        if (demandes.isEmpty()) {
            return List.of("Aucune demande d'achat ouverte pour le moment.");
        }
        int debut = (Math.max(page, 1) - 1) * DEMANDES_PAR_ENVOI;
        if (debut >= demandes.size()) {
            return List.of("Plus d'autre demande. Envoie DEMANDES pour revoir les premieres.");
        }
        int fin = Math.min(debut + DEMANDES_PAR_ENVOI, demandes.size());
        List<String> messages = new java.util.ArrayList<>();
        for (DemandeResumee demande : demandes.subList(debut, fin)) {
            messages.add(tronquer("Demande " + demande.code() + " : " + demande.produit() + " " + demande.quantite()
                    + " a " + demande.prixParKg() + "/kg, livraison " + demande.lieu() + " avant le "
                    + demande.avantLe() + ". Pour vendre : VENDRE " + demande.code()));
        }
        int restantes = demandes.size() - fin;
        if (restantes > 0) {
            messages.add(tronquer(restantes + (restantes > 1 ? " autres demandes" : " autre demande")
                    + ". Envoie DEMANDES " + (produitFiltre == null ? "" : produitFiltre.toUpperCase() + " ")
                    + (page + 1) + " pour la suite."));
        }
        return messages;
    }

    public String reponseADemande(String code, Filiere filiere, Kilogrammes quantite, Fcfa prixParKg) {
        return tronquer("Reponse envoyee pour " + code + " : " + quantite + " de " + filiere.libelle() + " a "
                + prixParKg + "/kg. L'acheteur decide, tu seras prevenu par SMS.");
    }

    public String propositionAuProducteur(String code, Filiere filiere, Kilogrammes quantite,
                                          UniteTerrain unite, Fcfa prixTotal, String lieu) {
        BigDecimal enUnite = quantite.en(unite);
        return tronquer("Demande " + code + " : " + enUnite.stripTrailingZeros().toPlainString()
                + " " + unite.libelle() + " de " + filiere.libelle() + " pour " + prixTotal
                + " a " + lieu + ". Reponds OUI " + code + " ou NON " + code + ".");
    }

    public String confirmationOffre(Filiere filiere, Kilogrammes quantite, UniteTerrain unite) {
        return tronquer("Offre enregistree : " + quantite.en(unite).stripTrailingZeros().toPlainString()
                + " " + unite.libelle() + " de " + filiere.libelle()
                + ". Tu seras prevenu des qu'un acheteur correspond.");
    }

    public record PrixResume(String produit, String paye, String kilosVendus, String demandeMin,
                             String demandeMax, int offres) {

        public String reference() { return paye != null ? paye : demandeMin; }
    }

    public String prix(PrixResume prix) {
        StringBuilder message = new StringBuilder("Prix " + prix.produit() + " :");
        if (prix.paye() != null) {
            message.append(" vendu ").append(prix.paye()).append("/kg ces 7 jours (").append(prix.kilosVendus())
                    .append(").");
        } else {
            message.append(" aucune vente ces 7 jours.");
        }
        if (prix.offres() > 0) {
            message.append(" En ligne : ").append(prix.demandeMin().equals(prix.demandeMax()) ? prix.demandeMin()
                    : prix.demandeMin() + " a " + prix.demandeMax()).append("/kg, ").append(prix.offres())
                    .append(prix.offres() > 1 ? " offres." : " offre.");
        }
        return tronquer(message.toString());
    }

    public String aucunPrix(String produit) {
        return tronquer(produit == null
                ? "Pas encore de prix cette semaine. Envoie DEMANDES pour voir ce que les acheteurs cherchent."
                : "Pas encore de prix pour " + produit + " cette semaine.");
    }

    public String resumePrix(List<PrixResume> prix) {
        List<String> morceaux = new java.util.ArrayList<>();
        int longueur = 0;
        for (PrixResume p : prix) {
            String morceau = p.produit() + " " + p.reference();
            if (longueur + morceau.length() + 2 > LONGUEUR_MAXIMALE - 45) break;
            morceaux.add(morceau);
            longueur += morceau.length() + 2;
        }
        if (morceaux.isEmpty()) {
            return aucunPrix(null);
        }
        return tronquer("Prix/kg du jour : " + String.join(", ", morceaux) + ". Detail : PRIX <produit>");
    }

    public String numeroInconnu() {
        return tronquer("Ce numero n'est pas inscrit sur Jaay-Jend. Inscris-toi sur le site ou passe par "
                + "l'agent relais de ta zone.");
    }

    public String refus(String raison) {
        return tronquer("Impossible : " + (raison == null || raison.isBlank() ? "demande refusee" : raison)
                + ". Envoie AIDE pour les commandes.");
    }

    public String incomprehension(String explication) {
        return tronquer("Message non compris (" + explication + "). Envoie AIDE pour la liste des commandes.");
    }

    private String tronquer(String message) {
        return TexteSms.preparer(message);
    }
}
