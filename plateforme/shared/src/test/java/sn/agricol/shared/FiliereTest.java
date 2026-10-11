package sn.agricol.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FiliereTest {

    @ParameterizedTest
    @CsvSource({"oignon,OIGNON", "Arachide,ARACHIDE", "MAIS,MAIS", "maïs,MAIS", "piment,PIMENT",
            "pomme,POMME_DE_TERRE", "PDT,POMME_DE_TERRE", "pomme de terre,POMME_DE_TERRE"})
    @DisplayName("les produits se lisent sans tenir compte de la casse, des accents ni des abréviations")
    void lisLesProduits(String saisie, Filiere attendue) {
        assertEquals(attendue, Filiere.depuisSaisie(saisie));
    }

    @Test
    void refuseUnProduitInconnu() {
        assertThrows(IllegalArgumentException.class, () -> Filiere.depuisSaisie("mangue"));
    }
}
