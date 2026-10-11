package sn.agricol.app.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import sn.agricol.app.sms.DepotSmsRecus;
import sn.agricol.app.sms.ServiceSmsEntrant;
import sn.agricol.app.sms.SmsRecu;
import sn.agricol.notification.JournalSms;
import sn.agricol.notification.android.SignatureWebhook;
import sn.agricol.shared.NumeroTelephone;

@RestController
public class ControleurSmsAndroid {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ControleurSmsAndroid.class);

    private final ServiceSmsEntrant serviceSms;
    private final DepotSmsRecus dejaRecus;
    private final JournalSms journal;
    private final ObjectMapper convertisseur;
    private final String cleSignature;

    public ControleurSmsAndroid(ServiceSmsEntrant serviceSms, DepotSmsRecus dejaRecus, JournalSms journal,
                                ObjectMapper convertisseur,
                                @Value("${agricol.sms.android.cle-signature:}") String cleSignature) {
        this.serviceSms = serviceSms;
        this.dejaRecus = dejaRecus;
        this.journal = journal;
        this.convertisseur = convertisseur;
        this.cleSignature = cleSignature;
    }

    @PostMapping("/sms/android")
    public ResponseEntity<Void> recevoir(@RequestBody String corps,
                                         @RequestHeader(name = "X-Signature", required = false) String signature,
                                         @RequestHeader(name = "X-Timestamp", required = false) String horodatage) {
        if (cleSignature.isBlank()) {
            JOURNAL.warn("SMS du téléphone refusé : SMS_ANDROID_CLE n'est pas configurée");
            return ResponseEntity.status(503).build();
        }
        if (!SignatureWebhook.valide(cleSignature, corps, horodatage, signature, Instant.now())) {
            JOURNAL.warn("SMS du téléphone refusé : signature invalide ou expirée");
            return ResponseEntity.status(401).build();
        }

        JsonNode envoi;
        try {
            envoi = convertisseur.readTree(corps);
        } catch (IOException e) {
            return ResponseEntity.badRequest().build();
        }
        if (!"sms:received".equals(envoi.path("event").asText())) {
            return ResponseEntity.ok().build();
        }
        JsonNode sms = envoi.path("payload");
        String identifiant = sms.path("messageId").asText(envoi.path("id").asText(""));
        String expediteur = sms.path("sender").asText("");
        String texte = sms.path("message").asText("");
        if (identifiant.isBlank() || dejaRecus.existsById(identifiant)) {
            return ResponseEntity.ok().build();
        }

        try {
            NumeroTelephone numero = NumeroTelephone.de(expediteur);
            journal.entrant(numero, texte);
            serviceSms.traiter(numero.format(), texte);
        } catch (RuntimeException e) {
            JOURNAL.info("SMS reçu de {} non traité : {}", expediteur.length() > 4
                    ? expediteur.substring(0, expediteur.length() - 4) + "****" : "?", e.getMessage());
        }
        dejaRecus.save(new SmsRecu(identifiant, Instant.now()));
        return ResponseEntity.ok().build();
    }
}
