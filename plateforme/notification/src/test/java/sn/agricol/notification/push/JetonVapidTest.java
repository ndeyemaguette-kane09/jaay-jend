package sn.agricol.notification.push;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JetonVapidTest {

    @Test
    @DisplayName("le jeton vise l'origine du service de push, expire dans 12 h et sa signature se vérifie")
    void jetonSigneEtVerifiable() throws Exception {
        KeyPair paire = CleEc.generer();
        JetonVapid vapid = new JetonVapid((ECPrivateKey) paire.getPrivate(), (ECPublicKey) paire.getPublic(),
                "mailto:equipe@jaay-jend.sn");
        Instant maintenant = Instant.parse("2026-10-21T08:00:00Z");

        String entete = vapid.autorisation("https://fcm.googleapis.com/fcm/send/abc123", maintenant);

        assertTrue(entete.startsWith("vapid t="));
        assertTrue(entete.endsWith(", k=" + vapid.clePublique()));
        String jeton = entete.substring("vapid t=".length(), entete.indexOf(", k="));
        String[] morceaux = jeton.split("\\.");
        String revendications = new String(CleEc.decoder(morceaux[1]), StandardCharsets.UTF_8);
        assertEquals("{\"aud\":\"https://fcm.googleapis.com\",\"exp\":" + maintenant.plusSeconds(43200).getEpochSecond()
                + ",\"sub\":\"mailto:equipe@jaay-jend.sn\"}", revendications);

        Signature verification = Signature.getInstance("SHA256withECDSAinP1363Format");
        verification.initVerify(paire.getPublic());
        verification.update((morceaux[0] + "." + morceaux[1]).getBytes(StandardCharsets.US_ASCII));
        assertTrue(verification.verify(CleEc.decoder(morceaux[2])));
    }
}
