package sn.agricol.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UniteTerrainTest {

    @ParameterizedTest
    @CsvSource({"SAC,SAC", "sacs,SAC", "Caisse,CAISSE", "caisses,CAISSE", "kilo,KG", "TONNE,TONNE", "sac25,SAC25", "Sac50,SAC50"})
    void accepteLesEcrituresDuTerrain(String saisie, UniteTerrain attendue) {
        assertEquals(attendue, UniteTerrain.depuisSaisie(saisie));
    }

    @Test
    void refuseUneUniteInconnue() {
        assertThrows(IllegalArgumentException.class, () -> UniteTerrain.depuisSaisie("brouette"));
    }
}
