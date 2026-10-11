package sn.agricol.commande.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;

class ReglementLivraisonTest {

    private static final Fcfa PRIX = Fcfa.de(175);

    private final ReglementLivraison reglement = new ReglementLivraison();

    @Test
    @DisplayName("une livraison complète est due en totalité")
    void livraisonComplete() {
        Reglement calcul = reglement.calculer(Kilogrammes.de(100), Kilogrammes.de(100),
                Kilogrammes.ZERO, PRIX);

        assertEquals(Fcfa.de(17500), calcul.montantDu());
        assertEquals(Fcfa.ZERO, calcul.ecart());
        assertTrue(calcul.livraisonComplete());
    }

    @Test
    @DisplayName("100 kg commandés, 92 livrés dont 10 abîmés : 82 kg payés")
    void proprataDuPoidsConforme() {
        Reglement calcul = reglement.calculer(Kilogrammes.de(100), Kilogrammes.de(82),
                Kilogrammes.de(10), PRIX);

        assertEquals(Fcfa.de(14350), calcul.montantDu());
        assertEquals(Kilogrammes.de(8), calcul.poidsManquant());
        assertEquals(Fcfa.de(3150), calcul.ecart());
        assertFalse(calcul.livraisonComplete());
        assertEquals(0, calcul.tauxConformite().compareTo(new BigDecimal("0.8200")));
    }

    @Test
    void unLotEntierementRebuteNeDoitRien() {
        Reglement calcul = reglement.calculer(Kilogrammes.de(100), Kilogrammes.ZERO,
                Kilogrammes.de(100), PRIX);

        assertEquals(Fcfa.ZERO, calcul.montantDu());
    }

    @Test
    void refuseUnPoidsConstateSuperieurAuPoidsCommande() {
        assertThrows(IllegalArgumentException.class, () -> reglement.calculer(Kilogrammes.de(100),
                Kilogrammes.de(95), Kilogrammes.de(10), PRIX));
    }

    @Test
    @DisplayName("le délai de contestation court deux heures à partir du constat")
    void delaiDeContestation() {
        Instant constat = Instant.parse("2026-09-01T10:00:00Z");

        assertEquals(Instant.parse("2026-09-01T12:00:00Z"), reglement.finDuDelaiDeContestation(constat));
        assertFalse(reglement.delaiExpire(constat, Instant.parse("2026-09-01T11:59:00Z")));
        assertTrue(reglement.delaiExpire(constat, Instant.parse("2026-09-01T12:00:00Z")));
    }
}
