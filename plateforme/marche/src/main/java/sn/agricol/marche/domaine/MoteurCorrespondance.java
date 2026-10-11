package sn.agricol.marche.domaine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import sn.agricol.shared.Kilogrammes;

public class MoteurCorrespondance {

    static final int POIDS_PRIX = 30;
    static final int POIDS_DISTANCE = 25;
    static final int POIDS_FENETRE = 20;
    static final int POIDS_COUVERTURE = 15;
    static final int POIDS_FIABILITE = 10;

    private static final BigDecimal SEUIL_QUANTITE_NEGLIGEABLE = new BigDecimal("0.10");

    public List<Correspondance> classer(CritereBesoin besoin, List<? extends PropositionOffre> offres) {
        List<Correspondance> resultats = new ArrayList<>();
        for (PropositionOffre offre : offres) {
            resultats.add(evaluer(besoin, offre));
        }
        resultats.sort(Comparator.comparingInt(Correspondance::score).reversed());
        return resultats;
    }

    public Correspondance evaluer(CritereBesoin besoin, PropositionOffre offre) {
        if (offre.filiere() != besoin.filiere()) {
            return Correspondance.rejetee(offre.reference(), Rejet.FILIERE_DIFFERENTE);
        }
        if (!offre.qualite().satisfait(besoin.qualiteMinimale())) {
            return Correspondance.rejetee(offre.reference(), Rejet.QUALITE_INSUFFISANTE);
        }
        if (offre.disponibleLe().isBefore(besoin.debutFenetre())
                || offre.disponibleLe().isAfter(besoin.finFenetre())) {
            return Correspondance.rejetee(offre.reference(), Rejet.HORS_FENETRE);
        }

        double distance = offre.lieuEnlevement().distanceKm(besoin.lieuLivraison());
        if (distance > besoin.rayonMaximalKm()) {
            return Correspondance.rejetee(offre.reference(), Rejet.TROP_LOIN);
        }

        BigDecimal couverture = offre.quantiteDisponible().ratioCouverture(besoin.quantite());
        if (couverture.compareTo(SEUIL_QUANTITE_NEGLIGEABLE) < 0) {
            return Correspondance.rejetee(offre.reference(), Rejet.QUANTITE_NEGLIGEABLE);
        }

        List<String> raisons = new ArrayList<>();

        BigDecimal ecartPrix = ecartPrixPourcent(besoin, offre);
        int notePrix = notePrix(ecartPrix);
        if (ecartPrix.signum() <= 0) {
            raisons.add("prix inférieur ou égal à la cible (" + ecartPrix.abs() + " % en dessous)");
        } else {
            raisons.add("prix supérieur de " + ecartPrix + " % à la cible");
        }

        int noteDistance = noteDistance(distance, besoin.rayonMaximalKm());
        raisons.add(Math.round(distance) + " km du point de livraison");

        int noteFenetre = noteFenetre(besoin, offre);
        raisons.add("disponible le " + offre.disponibleLe());

        int noteCouverture = (int) Math.round(couverture.doubleValue() * POIDS_COUVERTURE);
        raisons.add("couvre " + couverture.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP)
                + " % du besoin");

        int noteFiabilite = Math.round(offre.indiceFiabilite() * POIDS_FIABILITE / 100f);
        if (offre.indiceFiabilite() >= 75) raisons.add("producteur fiable sur ses livraisons passées");

        int score = notePrix + noteDistance + noteFenetre + noteCouverture + noteFiabilite;

        Kilogrammes retenue = offre.quantiteDisponible().couvre(besoin.quantite())
                ? besoin.quantite()
                : offre.quantiteDisponible();

        return new Correspondance(offre.reference(), score, retenue, ecartPrix,
                Math.round(distance * 10) / 10.0, raisons, null);
    }

    private BigDecimal ecartPrixPourcent(CritereBesoin besoin, PropositionOffre offre) {
        BigDecimal cible = besoin.prixCibleParKg().valeur();
        if (cible.signum() == 0) return BigDecimal.ZERO;
        return offre.prixDemandeParKg().valeur().subtract(cible)
                .multiply(BigDecimal.valueOf(100))
                .divide(cible, 1, RoundingMode.HALF_UP);
    }

    private int notePrix(BigDecimal ecartPourcent) {
        double e = ecartPourcent.doubleValue();
        if (e <= -10) return POIDS_PRIX;
        if (e >= 25) return 0;
        double proportion = (25 - e) / 35.0;
        return (int) Math.round(proportion * POIDS_PRIX);
    }

    private int noteDistance(double distanceKm, int rayonMaximalKm) {
        if (rayonMaximalKm <= 0) return 0;
        double proportion = 1 - (distanceKm / rayonMaximalKm);
        return (int) Math.round(Math.max(0, proportion) * POIDS_DISTANCE);
    }

    private int noteFenetre(CritereBesoin besoin, PropositionOffre offre) {
        long largeur = besoin.debutFenetre().until(besoin.finFenetre()).getDays();
        if (largeur <= 0) return POIDS_FENETRE;
        long position = besoin.debutFenetre().until(offre.disponibleLe()).getDays();
        double proportion = 1 - ((double) position / largeur);
        return (int) Math.round(Math.max(0, proportion) * POIDS_FENETRE);
    }
}
