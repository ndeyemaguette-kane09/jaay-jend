package sn.agricol.marche.domaine;

import java.math.BigDecimal;
import java.util.List;
import sn.agricol.shared.Kilogrammes;

public record Correspondance(
        String referenceOffre,
        int score,
        Kilogrammes quantiteRetenue,
        BigDecimal ecartPrixPourcent,
        double distanceKm,
        List<String> raisons,
        Rejet rejet) {

    public boolean retenue() { return rejet == null; }

    public static Correspondance rejetee(String referenceOffre, Rejet rejet) {
        return new Correspondance(referenceOffre, 0, Kilogrammes.ZERO, BigDecimal.ZERO, 0,
                List.of(rejet.motif()), rejet);
    }
}
