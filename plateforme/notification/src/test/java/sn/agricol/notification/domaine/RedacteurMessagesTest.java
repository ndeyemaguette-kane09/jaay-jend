package sn.agricol.notification.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.UniteTerrain;

class RedacteurMessagesTest {

    private final RedacteurMessages redacteur = new RedacteurMessages();

    @Test
    @DisplayName("aucun message ne dépasse 160 caractères")
    void respecteLaLimiteDUnSms() {
        assertTrue(redacteur.aide().length() <= RedacteurMessages.LONGUEUR_MAXIMALE);
        assertTrue(redacteur.incomprehension("unite inconnue : brouette").length()
                <= RedacteurMessages.LONGUEUR_MAXIMALE);
        assertTrue(redacteur.confirmationOffre(Filiere.OIGNON, Kilogrammes.de(4000), UniteTerrain.SAC50).length()
                <= RedacteurMessages.LONGUEUR_MAXIMALE);
    }

    private static java.util.List<RedacteurMessages.DemandeResumee> demandes(int nombre) {
        java.util.List<RedacteurMessages.DemandeResumee> demandes = new java.util.ArrayList<>();
        for (int i = 0; i < nombre; i++) {
            demandes.add(new RedacteurMessages.DemandeResumee("D7K2" + i, "pomme de terre", "12000 kg",
                    "1250 FCFA", "Marché Thiaroye", "15/10"));
        }
        return demandes;
    }

    @Test
    @DisplayName("chaque demande part dans son propre SMS, avec son code et la commande pour vendre")
    void uneDemandeParSmsAvecSonCode() {
        java.util.List<String> messages = redacteur.demandes(demandes(3), null, 1);

        assertEquals(3, messages.size());
        for (String message : messages) {
            assertTrue(message.length() <= RedacteurMessages.LONGUEUR_MAXIMALE, message);
        }
        assertTrue(messages.get(0).startsWith("Demande D7K20 : pomme de terre 12000 kg a 1250 FCFA/kg"));
        assertTrue(messages.get(0).endsWith("VENDRE D7K20"), messages.get(0));
    }

    @Test
    @DisplayName("au-delà de cinq demandes, un dernier SMS indique comment avoir la suite")
    void annonceLaSuite() {
        java.util.List<String> premiere = redacteur.demandes(demandes(7), "oignon", 1);
        assertEquals(6, premiere.size());
        assertEquals("2 autres demandes. Envoie DEMANDES OIGNON 2 pour la suite.", premiere.get(5));

        java.util.List<String> seconde = redacteur.demandes(demandes(7), "oignon", 2);
        assertEquals(2, seconde.size());
        assertTrue(seconde.get(1).contains("D7K26"));
    }

    @Test
    void ditQuAucuneDemandeNEstOuverte() {
        assertTrue(redacteur.demandes(java.util.List.of(), null, 1).get(0).startsWith("Aucune demande"));
    }

    @Test
    void laPropositionPorteLeCodeDeReponse() {
        String message = redacteur.propositionAuProducteur("A42", Filiere.OIGNON, Kilogrammes.de(3000),
                UniteTerrain.SAC50, Fcfa.de(525000), "Marché Thiaroye");
        assertTrue(message.contains("A42"));
        assertTrue(message.length() <= RedacteurMessages.LONGUEUR_MAXIMALE);
    }
}
