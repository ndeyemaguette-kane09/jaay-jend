package sn.agricol.marche.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LieuTest {

    @Test
    @DisplayName("Potou–Thiaroye tombe dans la fourchette réelle du corridor")
    void calculeUneDistanceRealiste() {
        double distance = new Lieu("Potou", 15.6300, -16.5300)
                .distanceKm(new Lieu("Thiaroye", 14.7500, -17.3500));

        assertTrue(distance > 100 && distance < 160, "distance calculée : " + distance);
    }

    @Test
    void laDistanceAsoiMemeEstNulle() {
        Lieu lieu = new Lieu("Potou", 15.63, -16.53);
        assertEquals(0.0, lieu.distanceKm(lieu), 0.001);
    }
}
