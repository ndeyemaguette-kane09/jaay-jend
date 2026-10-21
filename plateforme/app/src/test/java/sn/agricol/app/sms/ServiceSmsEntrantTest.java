package sn.agricol.app.sms;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.prix.ServicePrix;
import sn.agricol.app.transaction.ServiceTransaction;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.notification.domaine.AnalyseurSmsEntrant;
import sn.agricol.notification.domaine.PasserelleSms;
import sn.agricol.notification.domaine.RedacteurMessages;
import sn.agricol.shared.NumeroTelephone;

class ServiceSmsEntrantTest {

    private static final NumeroTelephone NUMERO = NumeroTelephone.de("771234567");

    private final PasserelleSms passerelle = mock(PasserelleSms.class);
    private final ServiceActeurs serviceActeurs = mock(ServiceActeurs.class);
    private final ServiceTransaction serviceTransaction = mock(ServiceTransaction.class);
    private final PlatformTransactionManager gestionnaire = mock(PlatformTransactionManager.class);
    private final TransactionStatus etat = mock(TransactionStatus.class);
    private ServiceSmsEntrant service;

    @BeforeEach
    void preparer() {
        when(gestionnaire.getTransaction(any())).thenReturn(etat);
        service = new ServiceSmsEntrant(new AnalyseurSmsEntrant(), new RedacteurMessages(), passerelle,
                serviceActeurs, mock(ServiceMarche.class), serviceTransaction, gestionnaire, mock(ServicePrix.class));
    }

    @Test
    @DisplayName("un numéro inconnu reçoit une réponse au lieu d'un silence")
    void repondAUnNumeroInconnu() {
        when(serviceActeurs.chercherParTelephone(NUMERO)).thenReturn(Optional.empty());

        service.traiter("771234567", "DEMANDES");

        assertTrue(envoye().contains("pas inscrit"));
    }

    @Test
    @DisplayName("un acheteur qui demande les demandes d'achat reçoit un refus explicite")
    void refuseUnAcheteurSansSilence() {
        when(serviceActeurs.chercherParTelephone(NUMERO))
                .thenReturn(Optional.of(new Acteur("Grossiste", NUMERO, Role.ACHETEUR, "Dakar")));

        service.traiter("771234567", "DEMANDES");

        assertTrue(envoye().startsWith("Impossible"));
    }

    @Test
    @DisplayName("une action qui échoue est annulée, et l'explication part dans une nouvelle transaction")
    void annuleLActionEtRepondQuandMeme() {
        when(serviceActeurs.chercherParTelephone(NUMERO))
                .thenReturn(Optional.of(new Acteur("Potou", NUMERO, Role.PRODUCTEUR, "Potou")));
        when(serviceTransaction.repondreParSms(eq("A42"), anyBoolean(), any()))
                .thenThrow(new IllegalStateException("cette proposition a expire"));

        service.traiter("771234567", "OUI A42");

        verify(gestionnaire).rollback(etat);
        assertTrue(envoye().contains("cette proposition a expire"));
    }

    private String envoye() {
        ArgumentCaptor<String> texte = ArgumentCaptor.forClass(String.class);
        verify(passerelle).envoyer(eq(NUMERO), texte.capture());
        return texte.getValue();
    }
}
