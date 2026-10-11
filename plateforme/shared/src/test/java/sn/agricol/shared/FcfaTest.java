package sn.agricol.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FcfaTest {

    @Test
    @DisplayName("la commission de 2,5 % sur 525 000 FCFA vaut 13 125 FCFA")
    void calculeLaCommission() {
        assertEquals(Fcfa.de(13125), Fcfa.de(525000).pourcentage(new BigDecimal("2.5")));
    }

    @Test
    void arrondiAuFrancEntier() {
        assertEquals(Fcfa.de(1), Fcfa.de(new BigDecimal("0.6")));
    }

    @Test
    void additionneEtSoustrait() {
        assertEquals(Fcfa.de(300), Fcfa.de(500).moins(Fcfa.de(200)));
        assertEquals(Fcfa.de(700), Fcfa.de(500).plus(Fcfa.de(200)));
    }
}
