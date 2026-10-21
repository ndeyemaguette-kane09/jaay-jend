package sn.agricol.marche.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sn.agricol.marche.domaine.ReleveDesPrix.PrixProduit;
import sn.agricol.marche.domaine.ReleveDesPrix.Vente;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;

class ReleveDesPrixTest {

    private static BigDecimal n(long valeur) { return BigDecimal.valueOf(valeur); }

    @Test
    @DisplayName("le prix payé est pondéré par le poids vendu")
    void prixPayePondere() {
        List<PrixProduit> releve = ReleveDesPrix.calculer(List.of(
                new Vente(Filiere.OIGNON, n(200), n(4000)),
                new Vente(Filiere.OIGNON, n(300), n(1000))), Map.of());

        PrixProduit oignon = releve.get(0);
        assertEquals(Fcfa.de(220), oignon.prixPaye());
        assertEquals(0, n(5000).compareTo(oignon.kilosVendus()));
        assertEquals(2, oignon.nombreVentes());
        assertFalse(oignon.aDesOffres());
    }

    @Test
    void prixDemandeAvecFourchette() {
        PrixProduit tomate = ReleveDesPrix.calculer(List.of(),
                Map.of(Filiere.TOMATE, List.of(n(150), n(250), new BigDecimal("199.50")))).get(0);

        assertNull(tomate.prixPaye());
        assertEquals(Fcfa.de(200), tomate.prixDemande());
        assertEquals(Fcfa.de(150), tomate.prixDemandeMinimum());
        assertEquals(Fcfa.de(250), tomate.prixDemandeMaximum());
        assertEquals(Fcfa.de(200), tomate.prixDeReference());
    }

    @Test
    @DisplayName("un produit sans vente ni offre n'apparaît pas, le plus actif vient en premier")
    void ordreEtAbsents() {
        List<PrixProduit> releve = ReleveDesPrix.calculer(List.of(new Vente(Filiere.PIMENT, n(600), n(50))),
                Map.of(Filiere.OIGNON, List.of(n(180), n(190))));

        assertEquals(2, releve.size());
        assertEquals(Filiere.OIGNON, releve.get(0).filiere());
        assertTrue(releve.stream().noneMatch(p -> p.filiere() == Filiere.TOMATE));
    }
}
