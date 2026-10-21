package sn.agricol.app.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.notification.push.ServicePush;

@RestController
public class ControleurPush {

    public record Cles(String p256dh, String auth) {}

    public record Abonnement(String endpoint, Cles keys) {}

    private final ServicePush servicePush;
    private final ActeurCourant acteurCourant;

    public ControleurPush(ServicePush servicePush, ActeurCourant acteurCourant) {
        this.servicePush = servicePush;
        this.acteurCourant = acteurCourant;
    }

    @PostMapping("/push/abonnement")
    public ResponseEntity<Void> abonner(@RequestBody Abonnement abonnement) {
        if (abonnement == null || abonnement.keys() == null) {
            return ResponseEntity.badRequest().build();
        }
        try {
            servicePush.abonner(acteurCourant.exiger().id(), abonnement.endpoint(), abonnement.keys().p256dh(),
                    abonnement.keys().auth());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/push/desabonnement")
    public ResponseEntity<Void> desabonner(@RequestBody Abonnement abonnement) {
        if (abonnement != null && abonnement.endpoint() != null) {
            servicePush.desabonner(acteurCourant.exiger().id(), abonnement.endpoint());
        }
        return ResponseEntity.noContent().build();
    }
}
