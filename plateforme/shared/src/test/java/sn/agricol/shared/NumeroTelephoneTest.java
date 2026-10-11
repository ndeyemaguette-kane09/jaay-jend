package sn.agricol.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NumeroTelephoneTest {

    @ParameterizedTest
    @ValueSource(strings = {"77 123 45 67", "771234567", "+221771234567", "00221771234567", "+221 77-123-45-67"})
    @DisplayName("toutes les écritures courantes donnent le même numéro")
    void normalise(String saisie) {
        assertEquals("+221771234567", NumeroTelephone.de(saisie).format());
    }

    @Test
    void extraitLaPartieNationale() {
        assertEquals("771234567", NumeroTelephone.de("+221771234567").national());
    }

    @ParameterizedTest
    @ValueSource(strings = {"338001122", "7712345", "", "abc"})
    void refuseLesNumerosNonMobiles(String saisie) {
        assertThrows(IllegalArgumentException.class, () -> NumeroTelephone.de(saisie));
    }
}
