package sn.agricol.commande.domaine;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CalculFiabilite {

    public static final int INDICE_INITIAL = 50;
    public static final int PENALITE_ANNULATION_TARDIVE = 10;

    private static final BigDecimal POIDS_HISTORIQUE = new BigDecimal("0.7");
    private static final BigDecimal POIDS_NOUVELLE_LIVRAISON = new BigDecimal("0.3");

    public int apresLivraison(int indiceActuel, BigDecimal tauxConformite) {
        BigDecimal note = tauxConformite.multiply(BigDecimal.valueOf(100));
        BigDecimal nouvel = BigDecimal.valueOf(indiceActuel).multiply(POIDS_HISTORIQUE)
                .add(note.multiply(POIDS_NOUVELLE_LIVRAISON));
        return borner(nouvel.setScale(0, RoundingMode.HALF_UP).intValue());
    }

    public int apresAnnulationTardive(int indiceActuel) {
        return borner(indiceActuel - PENALITE_ANNULATION_TARDIVE);
    }

    private int borner(int indice) { return Math.max(0, Math.min(100, indice)); }
}
