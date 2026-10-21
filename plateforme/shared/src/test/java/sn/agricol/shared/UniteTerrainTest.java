package sn.agricol.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UniteTerrainTest {

    @ParameterizedTest
    @CsvSource({"kilo,KG", "kgs,KG", "TONNE,TONNE", "tonnes,TONNE", "sac25,SAC25", "Sac50,SAC50", "SAC100,SAC100", "sac50s,SAC50"})
    void accepteLesEcrituresDuTerrain(String saisie, UniteTerrain attendue) {
        assertEquals(attendue, UniteTerrain.depuisSaisie(saisie));
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"sac", "sacs", "caisse", "carton", "tonneaux", "charrette"})
    void refuseUnContenantSansPoids(String saisie) {
        assertThrows(IllegalArgumentException.class, () -> UniteTerrain.depuisSaisie(saisie));
    }

    @Test
    void refuseUneUniteInconnue() {
        assertThrows(IllegalArgumentException.class, () -> UniteTerrain.depuisSaisie("brouette"));
    }
}
