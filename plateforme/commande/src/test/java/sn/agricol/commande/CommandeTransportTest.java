package sn.agricol.commande;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;

class CommandeTransportTest {

    private Commande commandeConfirmee() {
        Proposition proposition = new Proposition("FG39", UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), Kilogrammes.de(400), Fcfa.de(190));
        return new Commande("BQCK", proposition);
    }

    @Test
    @DisplayName("une commande confirmée n'a pas encore de transporteur")
    void neCommenceSansTransporteur() {
        assertNull(commandeConfirmee().transporteurId());
    }

    @Test
    @DisplayName("affecter un transport enregistre le transporteur et fait avancer la commande")
    void enregistreLeTransporteur() {
        Commande commande = commandeConfirmee();
        UUID transporteur = UUID.randomUUID();

        commande.affecterTransport(transporteur);

        assertEquals(transporteur, commande.transporteurId());
        assertEquals(StatutCommande.TRANSPORT_AFFECTE, commande.statut());
    }

    @Test
    @DisplayName("on ne réaffecte pas un transport déjà affecté")
    void refuseUneDeuxiemeAffectation() {
        Commande commande = commandeConfirmee();
        commande.affecterTransport(UUID.randomUUID());

        assertThrows(IllegalStateException.class, () -> commande.affecterTransport(UUID.randomUUID()));
    }

    @Test
    @DisplayName("l'administration peut changer de transporteur tant que la livraison n'est pas faite")
    void reaffecteLeTransporteur() {
        Commande commande = commandeConfirmee();
        commande.affecterTransport(UUID.randomUUID());
        UUID nouveau = UUID.randomUUID();

        commande.reaffecterTransport(nouveau);

        assertEquals(nouveau, commande.transporteurId());
        assertEquals(StatutCommande.TRANSPORT_AFFECTE, commande.statut());
    }

    @Test
    @DisplayName("on ne change pas de transporteur avant l'affectation initiale ni après la livraison")
    void refuseLaReaffectationHorsTransport() {
        Commande commande = commandeConfirmee();
        assertThrows(IllegalStateException.class, () -> commande.reaffecterTransport(UUID.randomUUID()));

        commande.affecterTransport(UUID.randomUUID());
        commande.declarerLivree();
        assertThrows(IllegalStateException.class, () -> commande.reaffecterTransport(UUID.randomUUID()));
    }

    @Test
    void lesStatutsParlentLeLangageDeLUtilisateur() {
        assertEquals("Terminée", StatutCommande.SOLDEE.libelle());
        assertEquals("En litige", StatutCommande.CONTESTEE.libelle());
        assertEquals(3, StatutCommande.RECEPTION_CONSTATEE.rang());
        assertEquals(3, StatutCommande.CONTESTEE.rang());
    }
}
