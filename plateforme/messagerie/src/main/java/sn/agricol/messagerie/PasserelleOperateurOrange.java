package sn.agricol.messagerie;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import sn.agricol.notification.orange.ClientSmsOrange;

@Component
@ConditionalOnProperty(name = "messagerie.operateur", havingValue = "orange")
public class PasserelleOperateurOrange implements PasserelleOperateur {

    private final ClientSmsOrange client;

    public PasserelleOperateurOrange(@Value("${messagerie.orange.identifiant}") String identifiant,
                                     @Value("${messagerie.orange.secret}") String secret,
                                     @Value("${messagerie.orange.numero-expediteur}") String numeroExpediteur,
                                     @Value("${messagerie.orange.nom-expediteur:}") String nomExpediteur,
                                     ObjectMapper convertisseur) {
        this.client = new ClientSmsOrange(identifiant, secret, numeroExpediteur, nomExpediteur, convertisseur,
                Clock.systemUTC());
    }

    @Override
    public void envoyer(String numero, String texte) {
        client.envoyer(numero, texte);
    }
}
