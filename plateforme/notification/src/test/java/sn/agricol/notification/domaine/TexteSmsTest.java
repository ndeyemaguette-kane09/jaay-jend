package sn.agricol.notification.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TexteSmsTest {

    @Test
    @DisplayName("les caractères hors alphabet GSM sont remplacés, les accents GSM restent")
    void convertitVersLAlphabetGsm() {
        assertEquals("Jaay-Jend : ton compte est activé, recu... à l'heure",
                TexteSms.preparer("Jaay-Jënd : ton compte est activé, reçu… à l’heure"));
        assertEquals("Livraison recue à Thiès", TexteSms.preparer("Livraison reçue à Thiès"));
        assertEquals("1 200 F", TexteSms.preparer("1 200 F"));
    }

    @Test
    @DisplayName("un message trop long est coupé à 160 caractères et se termine par trois points")
    void coupeAuDelaDe160() {
        String long_ = "x".repeat(200);
        String prepare = TexteSms.preparer(long_);
        assertEquals(TexteSms.LONGUEUR_MAXIMALE, TexteSms.longueur(prepare));
        assertTrue(prepare.endsWith("..."));
    }

    @Test
    void unMessageCourtNeChangePas() {
        assertEquals("Commande CM-42 confirmée pour 4000 FCFA.",
                TexteSms.preparer("Commande CM-42 confirmée pour 4000 FCFA."));
    }

    @Test
    @DisplayName("les caractères d'extension GSM comptent double")
    void lesCaracteresDExtensionComptentDouble() {
        assertEquals(6, TexteSms.longueur("€[]"));
        assertTrue(TexteSms.longueur(TexteSms.preparer("€".repeat(100))) <= TexteSms.LONGUEUR_MAXIMALE);
    }
}
