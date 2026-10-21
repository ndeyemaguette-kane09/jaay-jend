package sn.agricol.notification.push;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import sn.agricol.notification.DepotNotifications;
import sn.agricol.notification.Notification;

@Service
public class ServicePush {

    /**
     * Le serveur envoie des requêtes aux adresses fournies par les navigateurs : seuls les services de push
     * connus sont acceptés, sinon un compte pourrait faire appeler n'importe quelle adresse par le serveur.
     */
    private static final Set<String> SERVICES_ACCEPTES = Set.of(
            "fcm.googleapis.com", "updates.push.services.mozilla.com", "push.services.mozilla.com",
            "web.push.apple.com", "notify.windows.com");

    private static final int TEXTE_MAXIMAL = 400;

    private final DepotAbonnementsPush abonnements;
    private final DepotNotifications notifications;
    private final ClientWebPush client;
    private final TransactionTemplate transaction;

    public ServicePush(DepotAbonnementsPush abonnements, DepotNotifications notifications, ClientWebPush client,
                       PlatformTransactionManager gestionnaireTransactions) {
        this.abonnements = abonnements;
        this.notifications = notifications;
        this.client = client;
        this.transaction = new TransactionTemplate(gestionnaireTransactions);
    }

    public String clePublique() { return client.clePublique(); }

    public void abonner(UUID acteurId, String pointTerminaison, String cleP256dh, String cleAuth) {
        verifier(pointTerminaison, cleP256dh, cleAuth);
        transaction.executeWithoutResult(etat -> abonnements.findByPointTerminaison(pointTerminaison).ifPresentOrElse(
                existant -> existant.rattacher(acteurId, cleP256dh, cleAuth),
                () -> abonnements.save(new AbonnementPush(acteurId, pointTerminaison, cleP256dh, cleAuth))));
    }

    public void desabonner(UUID acteurId, String pointTerminaison) {
        transaction.executeWithoutResult(etat -> abonnements.findByPointTerminaison(pointTerminaison)
                .filter(abonnement -> abonnement.acteurId().equals(acteurId))
                .ifPresent(abonnements::delete));
    }

    /**
     * Une notification est poussée au plus une fois : elle est marquée traitée avant l'envoi. Si le push échoue,
     * elle reste visible dans les alertes du site.
     */
    public int diffuser() {
        record Envoi(AbonnementPush abonnement, byte[] message) {}
        List<Envoi> envois = transaction.execute(etat -> {
            List<Envoi> aFaire = new ArrayList<>();
            Instant maintenant = Instant.now();
            for (Notification notification : notifications.findTop50ByPushTraiteLeIsNullOrderByCreeeLeAsc()) {
                notification.marquerPushTraite(maintenant);
                byte[] message = message(notification);
                for (AbonnementPush abonnement : abonnements.findByActeurId(notification.destinataireId())) {
                    aFaire.add(new Envoi(abonnement, message));
                }
            }
            return aFaire;
        });
        List<UUID> expires = new ArrayList<>();
        int envoyes = 0;
        for (Envoi envoi : envois) {
            ClientWebPush.Resultat resultat = client.envoyer(envoi.abonnement(), envoi.message());
            if (resultat == ClientWebPush.Resultat.ENVOYE) envoyes++;
            if (resultat == ClientWebPush.Resultat.ABONNEMENT_EXPIRE) expires.add(envoi.abonnement().id());
        }
        if (!expires.isEmpty()) {
            transaction.executeWithoutResult(etat -> abonnements.deleteAllById(expires));
        }
        return envoyes;
    }

    static byte[] message(Notification notification) {
        String texte = notification.texte();
        if (texte.length() > TEXTE_MAXIMAL) texte = texte.substring(0, TEXTE_MAXIMAL - 3) + "...";
        String json = "{\"titre\":\"Jaay-Jënd\",\"texte\":" + json(texte) + ",\"lien\":"
                + (notification.lien() == null ? "\"/notifications\"" : json(notification.lien())) + "}";
        return json.getBytes(StandardCharsets.UTF_8);
    }

    private static String json(String texte) {
        StringBuilder resultat = new StringBuilder("\"");
        for (char c : texte.toCharArray()) {
            switch (c) {
                case '"' -> resultat.append("\\\"");
                case '\\' -> resultat.append("\\\\");
                case '\n' -> resultat.append("\\n");
                case '\r' -> resultat.append("\\r");
                case '\t' -> resultat.append("\\t");
                default -> {
                    if (c < 0x20) resultat.append(String.format("\\u%04x", (int) c));
                    else resultat.append(c);
                }
            }
        }
        return resultat.append('"').toString();
    }

    static void verifier(String pointTerminaison, String cleP256dh, String cleAuth) {
        if (pointTerminaison == null || pointTerminaison.length() > 1000) {
            throw new IllegalArgumentException("abonnement push invalide");
        }
        java.net.URI adresse;
        try {
            adresse = java.net.URI.create(pointTerminaison);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("abonnement push invalide");
        }
        String hote = adresse.getHost() == null ? "" : adresse.getHost().toLowerCase();
        boolean connu = SERVICES_ACCEPTES.stream().anyMatch(s -> hote.equals(s) || hote.endsWith("." + s));
        if (!"https".equals(adresse.getScheme()) || adresse.getPort() != -1 || !connu) {
            throw new IllegalArgumentException("service de push non reconnu");
        }
        try {
            if (CleEc.decoder(cleP256dh).length != 65 || CleEc.decoder(cleAuth).length != 16) {
                throw new IllegalArgumentException("clés push invalides");
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("clés push invalides");
        }
    }
}
