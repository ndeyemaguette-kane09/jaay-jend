package sn.agricol.commande;

import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;

class ServiceCommandeTest {

    @Test
    void seulLeProducteurDestinatairePeutRefuserLaProposition() {
        UUID producteur = UUID.randomUUID();
        Proposition proposition = new Proposition("A42", UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), producteur, Kilogrammes.de(100), Fcfa.de(200));

        assertThrows(IllegalArgumentException.class,
                () -> proposition.exigerProducteurDestinataire(UUID.randomUUID()));
    }
}
