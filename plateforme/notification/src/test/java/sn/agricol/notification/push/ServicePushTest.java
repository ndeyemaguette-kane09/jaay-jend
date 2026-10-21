package sn.agricol.notification.push;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.interfaces.ECPublicKey;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import sn.agricol.notification.Notification;

class ServicePushTest {

    private static final KeyPair NAVIGATEUR = CleEc.generer();
    private static final String P256DH = CleEc.encoder(CleEc.octetsPublics((ECPublicKey) NAVIGATEUR.getPublic()));
    private static final String AUTH = CleEc.encoder(new byte[16]);

    @ParameterizedTest
    @ValueSource(strings = {
            "https://fcm.googleapis.com/fcm/send/abc",
            "https://updates.push.services.mozilla.com/wpush/v2/abc",
            "https://web.push.apple.com/QGx3",
            "https://wns2-par02p.notify.windows.com/w/?token=abc"})
    void accepteLesServicesDePushConnus(String adresse) {
        assertDoesNotThrow(() -> ServicePush.verifier(adresse, P256DH, AUTH));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://fcm.googleapis.com/fcm/send/abc",
            "https://localhost:15672/api",
            "https://bus/api",
            "https://fcm.googleapis.com.exemple.com/x",
            "https://fcm.googleapis.com:8443/x",
            "https://169.254.169.254/latest"})
    @DisplayName("le serveur n'appelle jamais une adresse qui n'est pas un service de push connu")
    void refuseLesAutresAdresses(String adresse) {
        assertThrows(IllegalArgumentException.class, () -> ServicePush.verifier(adresse, P256DH, AUTH));
    }

    @Test
    void refuseDesClesMalFormees() {
        assertThrows(IllegalArgumentException.class,
                () -> ServicePush.verifier("https://fcm.googleapis.com/x", "abc", AUTH));
        assertThrows(IllegalArgumentException.class,
                () -> ServicePush.verifier("https://fcm.googleapis.com/x", P256DH, null));
    }

    @Test
    @DisplayName("le message poussé est un JSON avec le texte échappé et le lien de la notification")
    void construitLeMessage() {
        Notification notification = new Notification(UUID.randomUUID(), "Awa a dit \"oui\"\nà 10 h", "/commandes/1");
        assertEquals("{\"titre\":\"Jaay-Jënd\",\"texte\":\"Awa a dit \\\"oui\\\"\\nà 10 h\",\"lien\":\"/commandes/1\"}",
                new String(ServicePush.message(notification), StandardCharsets.UTF_8));
    }
}
