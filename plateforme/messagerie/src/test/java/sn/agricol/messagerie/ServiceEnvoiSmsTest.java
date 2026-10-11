package sn.agricol.messagerie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sn.agricol.shared.evenement.SmsDemande;

class ServiceEnvoiSmsTest {

    private final DepotSmsEnvoyes depot = mock(DepotSmsEnvoyes.class);
    private final PasserelleOperateur passerelle = mock(PasserelleOperateur.class);
    private final ServiceEnvoiSms service = new ServiceEnvoiSms(depot, passerelle);
    private final SmsDemande demande = new SmsDemande(UUID.randomUUID(), "+221771234567", "Bonjour", Instant.now());

    @Test
    void uneNouvelleDemandePartChezLOperateurEtEstMemorisee() {
        when(depot.existsById(demande.demandeId())).thenReturn(false);

        assertTrue(service.envoyer(demande));

        verify(passerelle).envoyer("+221771234567", "Bonjour");
        verify(depot).save(any(SmsEnvoye.class));
    }

    @Test
    void uneDemandeRelayeeDeuxFoisNePartQuUneFois() {
        when(depot.existsById(demande.demandeId())).thenReturn(true);

        assertFalse(service.envoyer(demande));

        verify(passerelle, never()).envoyer(anyString(), anyString());
        verify(depot, never()).save(any(SmsEnvoye.class));
    }

    @Test
    void unEchecOperateurNeMarquePasLaDemandeCommeServie() {
        when(depot.existsById(demande.demandeId())).thenReturn(false);
        doThrow(new IllegalStateException("réseau")).when(passerelle).envoyer(anyString(), anyString());

        assertThrows(IllegalStateException.class, () -> service.envoyer(demande));

        verify(depot, never()).save(any(SmsEnvoye.class));
    }

    @Test
    void leNumeroEstMasqueDansLesJournaux() {
        assertEquals("+22177***67", PasserelleOperateurJournal.masquer("+221771234567"));
    }
}
