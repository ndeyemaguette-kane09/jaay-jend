package sn.agricol.app.inscription;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sn.agricol.acteurs.Role;
import sn.agricol.app.inscription.VerificationNumero.Resultat;

class VerificationNumeroTest {

    private static final Instant ENVOI = Instant.parse("2026-10-21T08:00:00Z");

    private VerificationNumero envoyee() {
        VerificationNumero verification = VerificationNumero.pourInscription("+221771234567", "Awa", Role.PRODUCTEUR,
                "Potou", "empreinte");
        verification.nouveauCode("code", ENVOI);
        return verification;
    }

    @Test
    void leBonCodeDansLesDixMinutesEstValide() {
        assertEquals(Resultat.VALIDE, envoyee().essayer(true, ENVOI.plusSeconds(9 * 60)));
    }

    @Test
    @DisplayName("passé 10 minutes, même le bon code est refusé")
    void leCodeExpire() {
        assertEquals(Resultat.EXPIRE, envoyee().essayer(true, ENVOI.plusSeconds(10 * 60)));
    }

    @Test
    @DisplayName("au cinquième code faux, la vérification est épuisée, même si le sixième est bon")
    void cinqEssaisAuPlus() {
        VerificationNumero verification = envoyee();
        for (int i = 1; i < VerificationNumero.ESSAIS_AUTORISES; i++) {
            assertEquals(Resultat.FAUX, verification.essayer(false, ENVOI));
        }
        assertEquals(Resultat.EPUISE, verification.essayer(false, ENVOI));
        assertEquals(Resultat.EPUISE, verification.essayer(true, ENVOI));
        assertEquals(0, verification.essaisRestants());
    }

    @Test
    void unNouveauCodeRemetLesEssaisAZero() {
        VerificationNumero verification = envoyee();
        verification.essayer(false, ENVOI);
        verification.nouveauCode("autre", ENVOI.plusSeconds(120));
        assertEquals(VerificationNumero.ESSAIS_AUTORISES, verification.essaisRestants());
    }

    @Test
    @DisplayName("on ne renvoie pas de code moins d'une minute après le précédent")
    void delaiDeRenvoi() {
        VerificationNumero verification = envoyee();
        assertFalse(verification.peutRenvoyer(ENVOI.plusSeconds(59)));
        assertTrue(verification.peutRenvoyer(ENVOI.plusSeconds(60)));
    }
}
