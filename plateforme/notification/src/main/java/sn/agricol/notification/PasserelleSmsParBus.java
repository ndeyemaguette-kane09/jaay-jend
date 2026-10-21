package sn.agricol.notification;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.notification.domaine.PasserelleSms;
import sn.agricol.notification.domaine.TexteSms;
import sn.agricol.shared.NumeroTelephone;
import sn.agricol.shared.evenement.SmsDemande;
import sn.agricol.shared.outbox.PublicateurEvenements;

@Component
public class PasserelleSmsParBus implements PasserelleSms {

    private final PublicateurEvenements publicateur;

    public PasserelleSmsParBus(PublicateurEvenements publicateur) {
        this.publicateur = publicateur;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void envoyer(NumeroTelephone destinataire, String message) {
        publicateur.publier(new SmsDemande(UUID.randomUUID(), destinataire.format(),
                TexteSms.preparer(message), Instant.now()));
    }
}
