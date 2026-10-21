package sn.agricol.marche.domaine;

import java.time.LocalDate;
import sn.agricol.shared.Filiere;

/**
 * Une récolte se garde, sans froid, le nombre de jours de sa filière à partir du jour où elle est prête.
 * L'agriculteur est alerté avant la fin : un quart de la durée, entre 1 et 7 jours. Passé la date,
 * l'offre est retirée de la vente pour qu'aucun acheteur ne reçoive une marchandise abîmée.
 */
public final class Peremption {

    public enum Etat { FRAIS, A_ECOULER, PERIME }

    private static final int ALERTE_MINIMALE_JOURS = 1;
    private static final int ALERTE_MAXIMALE_JOURS = 7;

    private Peremption() {}

    public static LocalDate limite(Filiere filiere, LocalDate preteLe) {
        return preteLe.plusDays(filiere.joursConservationSansFroid());
    }

    public static int joursDAlerte(Filiere filiere) {
        return Math.max(ALERTE_MINIMALE_JOURS,
                Math.min(ALERTE_MAXIMALE_JOURS, filiere.joursConservationSansFroid() / 4));
    }

    public static Etat etat(Filiere filiere, LocalDate preteLe, LocalDate aujourdHui) {
        LocalDate limite = limite(filiere, preteLe);
        if (aujourdHui.isAfter(limite)) {
            return Etat.PERIME;
        }
        if (!aujourdHui.isBefore(limite.minusDays(joursDAlerte(filiere)))) {
            return Etat.A_ECOULER;
        }
        return Etat.FRAIS;
    }
}
