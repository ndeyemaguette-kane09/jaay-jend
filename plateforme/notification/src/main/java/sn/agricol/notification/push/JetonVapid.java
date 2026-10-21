package sn.agricol.notification.push;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.time.Duration;
import java.time.Instant;

/**
 * En-tête Authorization VAPID (RFC 8292) : un jeton ES256 signé par le serveur, valable 12 heures,
 * destiné au service de push qui héberge l'abonnement.
 */
public final class JetonVapid {

    public static final Duration VALIDITE = Duration.ofHours(12);

    private final ECPrivateKey privee;
    private final String publique;
    private final String contact;

    public JetonVapid(ECPrivateKey privee, ECPublicKey publique, String contact) {
        this.privee = privee;
        this.publique = CleEc.encoder(CleEc.octetsPublics(publique));
        this.contact = contact;
    }

    public String clePublique() { return publique; }

    public String autorisation(String pointTerminaison, Instant maintenant) {
        URI adresse = URI.create(pointTerminaison);
        String audience = adresse.getScheme() + "://" + adresse.getRawAuthority();
        String entete = encoder("{\"typ\":\"JWT\",\"alg\":\"ES256\"}");
        String revendications = encoder("{\"aud\":\"" + audience + "\",\"exp\":"
                + maintenant.plus(VALIDITE).getEpochSecond() + ",\"sub\":\"" + contact + "\"}");
        String signe = entete + "." + revendications;
        try {
            Signature signature = Signature.getInstance("SHA256withECDSAinP1363Format");
            signature.initSign(privee);
            signature.update(signe.getBytes(StandardCharsets.US_ASCII));
            return "vapid t=" + signe + "." + CleEc.encoder(signature.sign()) + ", k=" + publique;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("signature VAPID impossible", e);
        }
    }

    private static String encoder(String json) {
        return CleEc.encoder(json.getBytes(StandardCharsets.UTF_8));
    }
}
