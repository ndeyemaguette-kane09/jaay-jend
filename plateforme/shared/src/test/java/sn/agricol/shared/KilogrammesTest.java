package sn.agricol.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class KilogrammesTest {

    @Test
    @DisplayName("100 sacs de 40 kg font 4 tonnes")
    void convertitDepuisLUniteTerrain() {
        assertEquals(Kilogrammes.de(4000), Kilogrammes.depuis(new BigDecimal("100"), UniteTerrain.SAC));
    }

    @Test
    void reconvertitVersLUniteTerrain() {
        assertEquals(0, Kilogrammes.de(3000).en(UniteTerrain.SAC).compareTo(new BigDecimal("75.00")));
    }

    @Test
    void couvreLeBesoinQuandLaQuantiteSuffit() {
        assertTrue(Kilogrammes.de(3000).couvre(Kilogrammes.de(2500)));
        assertFalse(Kilogrammes.de(2000).couvre(Kilogrammes.de(2500)));
    }

    @Test
    @DisplayName("le ratio de couverture ne dépasse jamais 1")
    void plafonneLeRatioDeCouverture() {
        assertEquals(0, Kilogrammes.de(9000).ratioCouverture(Kilogrammes.de(3000)).compareTo(BigDecimal.ONE));
        assertEquals(0, Kilogrammes.de(1500).ratioCouverture(Kilogrammes.de(3000))
                .compareTo(new BigDecimal("0.5000")));
    }

    @Test
    void refuseUneQuantiteNegative() {
        assertThrows(IllegalArgumentException.class, () -> Kilogrammes.de(new BigDecimal("-1")));
    }

    @Test
    void valoriseAuPrixAuKilo() {
        assertEquals(Fcfa.de(525000), Kilogrammes.de(3000).valorise(Fcfa.de(175)));
    }
}
