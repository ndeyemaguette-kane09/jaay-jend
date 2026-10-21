package sn.agricol.notification.push;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;

public class ClientWebPush {

    public enum Resultat { ENVOYE, ABONNEMENT_EXPIRE, ECHEC }

    private static final Duration DELAI = Duration.ofSeconds(10);
    private static final long DUREE_DE_VIE_SECONDES = 86_400;

    private final JetonVapid vapid;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(DELAI).build();

    public ClientWebPush(JetonVapid vapid) {
        this.vapid = vapid;
    }

    public String clePublique() { return vapid.clePublique(); }

    /**
     * 404 et 410 veulent dire que le navigateur s'est désabonné : l'abonnement est à supprimer.
     */
    public Resultat envoyer(AbonnementPush abonnement, byte[] message) {
        byte[] corps = ChiffrementWebPush.chiffrer(message, CleEc.decoder(abonnement.cleP256dh()),
                CleEc.decoder(abonnement.cleAuth()));
        HttpRequest requete = HttpRequest.newBuilder(URI.create(abonnement.pointTerminaison()))
                .timeout(DELAI)
                .header("Authorization", vapid.autorisation(abonnement.pointTerminaison(), Instant.now()))
                .header("Content-Encoding", "aes128gcm")
                .header("Content-Type", "application/octet-stream")
                .header("TTL", String.valueOf(DUREE_DE_VIE_SECONDES))
                .header("Urgency", "normal")
                .POST(HttpRequest.BodyPublishers.ofByteArray(corps))
                .build();
        try {
            int statut = http.send(requete, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (statut == 404 || statut == 410) return Resultat.ABONNEMENT_EXPIRE;
            return statut / 100 == 2 ? Resultat.ENVOYE : Resultat.ECHEC;
        } catch (IOException e) {
            return Resultat.ECHEC;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Resultat.ECHEC;
        }
    }
}
