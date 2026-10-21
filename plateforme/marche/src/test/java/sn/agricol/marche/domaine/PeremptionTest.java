package sn.agricol.marche.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import sn.agricol.marche.domaine.Peremption.Etat;
import sn.agricol.shared.Filiere;

class PeremptionTest {

    private static final LocalDate PRETE = LocalDate.of(2026, 10, 1);

    @ParameterizedTest
    @CsvSource({"TOMATE,1", "PIMENT,2", "POMME_DE_TERRE,7", "OIGNON,7", "ARACHIDE,7"})
    @DisplayName("l'alerte arrive un quart de la durée avant la fin, entre 1 et 7 jours")
    void joursDAlerte(Filiere filiere, int attendu) {
        assertEquals(attendu, Peremption.joursDAlerte(filiere));
    }

    @Test
    @DisplayName("une tomate prête le 1er se garde jusqu'au 6, alerte le 5, périmée le 7")
    void cycleDUneTomate() {
        assertEquals(LocalDate.of(2026, 10, 6), Peremption.limite(Filiere.TOMATE, PRETE));
        assertEquals(Etat.FRAIS, Peremption.etat(Filiere.TOMATE, PRETE, LocalDate.of(2026, 10, 4)));
        assertEquals(Etat.A_ECOULER, Peremption.etat(Filiere.TOMATE, PRETE, LocalDate.of(2026, 10, 5)));
        assertEquals(Etat.A_ECOULER, Peremption.etat(Filiere.TOMATE, PRETE, LocalDate.of(2026, 10, 6)));
        assertEquals(Etat.PERIME, Peremption.etat(Filiere.TOMATE, PRETE, LocalDate.of(2026, 10, 7)));
    }

    @Test
    void unOignonResteFraisLongtemps() {
        assertEquals(Etat.FRAIS, Peremption.etat(Filiere.OIGNON, PRETE, PRETE.plusDays(100)));
        assertEquals(Etat.A_ECOULER, Peremption.etat(Filiere.OIGNON, PRETE, PRETE.plusDays(113)));
    }
}
