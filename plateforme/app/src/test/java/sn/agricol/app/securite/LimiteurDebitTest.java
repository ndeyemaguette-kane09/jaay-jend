package sn.agricol.app.securite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LimiteurDebitTest {

    private static final Instant T0 = Instant.parse("2026-10-21T08:00:00Z");

    @Test
    @DisplayName("au-delà du maximum sur la fenêtre, la demande est refusée")
    void refuseAuDelaDuMaximum() {
        LimiteurDebit limiteur = new LimiteurDebit(3, Duration.ofMinutes(1), 100);
        assertTrue(limiteur.autoriser("ip", T0));
        assertTrue(limiteur.autoriser("ip", T0.plusSeconds(1)));
        assertTrue(limiteur.autoriser("ip", T0.plusSeconds(2)));
        assertFalse(limiteur.autoriser("ip", T0.plusSeconds(3)));
        assertEquals(Duration.ofSeconds(57), limiteur.attenteAvantProchaine("ip", T0.plusSeconds(3)));
    }

    @Test
    @DisplayName("la fenêtre glisse : une minute après la première demande, une place se libère")
    void laFenetreGlisse() {
        LimiteurDebit limiteur = new LimiteurDebit(2, Duration.ofMinutes(1), 100);
        limiteur.autoriser("ip", T0);
        limiteur.autoriser("ip", T0.plusSeconds(30));
        assertFalse(limiteur.autoriser("ip", T0.plusSeconds(59)));
        assertTrue(limiteur.autoriser("ip", T0.plusSeconds(60)));
    }

    @Test
    void chaqueAdresseASonCompteur() {
        LimiteurDebit limiteur = new LimiteurDebit(1, Duration.ofMinutes(1), 100);
        assertTrue(limiteur.autoriser("a", T0));
        assertTrue(limiteur.autoriser("b", T0));
        assertFalse(limiteur.autoriser("a", T0));
    }

    @Test
    @DisplayName("la mémoire reste bornée : les fenêtres vides sont oubliées")
    void memoireBornee() {
        LimiteurDebit limiteur = new LimiteurDebit(1, Duration.ofMinutes(1), 10);
        for (int i = 0; i < 50; i++) {
            limiteur.autoriser("ip" + i, T0);
        }
        assertTrue(limiteur.autoriser("nouvelle", T0.plusSeconds(120)));
        assertTrue(limiteur.autoriser("ip0", T0.plusSeconds(120)));
    }
}
