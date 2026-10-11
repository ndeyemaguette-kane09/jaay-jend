package sn.agricol.app.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sn.agricol.app.sms.ServiceSmsEntrant;

@RestController
@RequestMapping("/sms")
public class ControleurSms {

    private final ServiceSmsEntrant service;
    private final String cle;
    private final boolean profilLocal;

    public ControleurSms(ServiceSmsEntrant service, @Value("${agricol.sms.entrant.cle:}") String cle,
                         Environment environnement) {
        this.service = service;
        this.cle = cle;
        this.profilLocal = environnement.matchesProfiles("local");
    }

    public record SmsRecu(String expediteur, String texte) {}

    public record Reponse(String message) {}

    @PostMapping("/entrant")
    public ResponseEntity<Reponse> recevoir(@RequestBody SmsRecu recu,
                                            @RequestHeader(name = "X-Cle-Passerelle", required = false) String clePresentee) {
        if (!autorise(clePresentee)) {
            return ResponseEntity.status(401).build();
        }
        try {
            return ResponseEntity.ok(new Reponse(service.traiter(recu.expediteur(), recu.texte())));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new Reponse(e.getMessage()));
        }
    }

    private boolean autorise(String clePresentee) {
        if (cle.isBlank()) {
            return profilLocal;
        }
        return clePresentee != null && MessageDigest.isEqual(cle.getBytes(StandardCharsets.UTF_8),
                clePresentee.getBytes(StandardCharsets.UTF_8));
    }
}
