package sn.agricol.commande.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CalculFiabiliteTest {

    private final CalculFiabilite calcul = new CalculFiabilite();

    @Test
    @DisplayName("une livraison parfaite fait monter l'indice sans le faire bondir")
    void monteApresUneBonneLivraison() {
        assertEquals(65, calcul.apresLivraison(50, BigDecimal.ONE));
        assertEquals(93, calcul.apresLivraison(90, BigDecimal.ONE));
    }

    @Test
    void descendApresUneLivraisonIncomplete() {
        assertEquals(60, calcul.apresLivraison(50, new BigDecimal("0.82")));
        assertEquals(35, calcul.apresLivraison(50, BigDecimal.ZERO));
    }

    @Test
    void resteDansLesBornes() {
        assertEquals(100, calcul.apresLivraison(100, BigDecimal.ONE));
        assertEquals(0, calcul.apresAnnulationTardive(5));
    }

    @Test
    @DisplayName("une annulation après affectation du transport coûte dix points")
    void penaliseLAnnulationTardive() {
        assertEquals(50, calcul.apresAnnulationTardive(60));
    }
}
