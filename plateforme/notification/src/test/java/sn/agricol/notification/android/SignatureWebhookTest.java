package sn.agricol.notification.android;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class SignatureWebhookTest {

    private static final String CLE = "cle-de-test";
    private static final String CORPS = "{\"event\":\"sms:received\",\"payload\":{\"message\":\"DEMANDES\"}}";
    private final Instant maintenant = Instant.ofEpochSecond(1_791_700_000L);
    private final String horodatage = String.valueOf(maintenant.getEpochSecond());

    @Test
    void accepteUnMessageSigneAvecLaBonneCle() {
        String signature = SignatureWebhook.calculer(CLE, CORPS, horodatage);
        assertTrue(SignatureWebhook.valide(CLE, CORPS, horodatage, signature, maintenant));
        assertTrue(SignatureWebhook.valide(CLE, CORPS, horodatage, signature.toUpperCase(), maintenant));
    }

    @Test
    void refuseUnCorpsModifieOuUneAutreCle() {
        String signature = SignatureWebhook.calculer(CLE, CORPS, horodatage);
        assertFalse(SignatureWebhook.valide(CLE, CORPS.replace("DEMANDES", "OUI A42"), horodatage, signature, maintenant));
        assertFalse(SignatureWebhook.valide("autre-cle", CORPS, horodatage, signature, maintenant));
        assertFalse(SignatureWebhook.valide("", CORPS, horodatage, signature, maintenant));
    }

    @Test
    void refuseUnMessageRejoueApresCinqMinutes() {
        String signature = SignatureWebhook.calculer(CLE, CORPS, horodatage);
        assertFalse(SignatureWebhook.valide(CLE, CORPS, horodatage, signature, maintenant.plusSeconds(301)));
        assertTrue(SignatureWebhook.valide(CLE, CORPS, horodatage, signature, maintenant.plusSeconds(299)));
    }
}
