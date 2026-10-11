package sn.agricol.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TacheAppelTest {

    private TacheAppel proposition() {
        return new TacheAppel(UUID.randomUUID(), "Proposition FG39 : 400 kg d'oignon", "FG39");
    }

    @Test
    @DisplayName("un appel à passer n'est pas encore traité")
    void commenceOuvert() {
        TacheAppel appel = proposition();

        assertFalse(appel.traitee());
        assertEquals("FG39", appel.codeProposition());
    }

    @Test
    @DisplayName("clôturer garde l'agent, la décision, la note et la lecture au producteur")
    void garde_la_trace_de_l_agent() {
        TacheAppel appel = proposition();
        UUID agent = UUID.randomUUID();

        appel.cloturer(agent, "ACCEPTEE", "  Prêt pour jeudi  ", true);

        assertTrue(appel.traitee());
        assertEquals(agent, appel.traiteePar());
        assertEquals("ACCEPTEE", appel.decision());
        assertEquals("Prêt pour jeudi", appel.note());
        assertTrue(appel.luAuProducteur());
    }

    @Test
    void uneNoteVideNEstPasConservee() {
        TacheAppel appel = proposition();

        appel.cloturer(UUID.randomUUID(), "APPEL_FAIT", "   ", true);

        assertNull(appel.note());
    }

    @Test
    @DisplayName("un appel déjà traité ne se rejoue pas")
    void refuseUneDeuxiemeCloture() {
        TacheAppel appel = proposition();
        appel.cloturer(UUID.randomUUID(), "REFUSEE", null, true);

        assertThrows(IllegalStateException.class,
                () -> appel.cloturer(UUID.randomUUID(), "ACCEPTEE", null, true));
    }
}
