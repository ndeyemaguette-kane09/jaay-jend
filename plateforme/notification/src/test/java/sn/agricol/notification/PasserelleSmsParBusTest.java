package sn.agricol.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sn.agricol.shared.NumeroTelephone;
import sn.agricol.shared.evenement.Evenement;
import sn.agricol.shared.evenement.SmsDemande;
import sn.agricol.shared.outbox.PublicateurEvenements;

class PasserelleSmsParBusTest {

    @Test
    void lEnvoiDevientUnEvenementDansLOutbox() {
        PublicateurEvenements publicateur = mock(PublicateurEvenements.class);
        new PasserelleSmsParBus(publicateur).envoyer(NumeroTelephone.de("77 123 45 67"), "Bonjour");

        ArgumentCaptor<Evenement> publie = ArgumentCaptor.forClass(Evenement.class);
        verify(publicateur).publier(publie.capture());
        SmsDemande demande = (SmsDemande) publie.getValue();
        assertEquals("+221771234567", demande.destinataire());
        assertEquals("Bonjour", demande.texte());
        assertEquals(SmsDemande.NOM, demande.nom());
    }
}
