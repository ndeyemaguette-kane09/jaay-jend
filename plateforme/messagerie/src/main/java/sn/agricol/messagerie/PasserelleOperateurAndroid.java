package sn.agricol.messagerie;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import sn.agricol.notification.android.ClientSmsGatewayAndroid;

@Component
@ConditionalOnProperty(name = "messagerie.operateur", havingValue = "android")
public class PasserelleOperateurAndroid implements PasserelleOperateur {

    private final ClientSmsGatewayAndroid client;

    public PasserelleOperateurAndroid(@Value("${messagerie.android.url}") String url,
                                      @Value("${messagerie.android.utilisateur}") String utilisateur,
                                      @Value("${messagerie.android.mot-de-passe}") String motDePasse,
                                      ObjectMapper convertisseur) {
        this.client = new ClientSmsGatewayAndroid(url, utilisateur, motDePasse, convertisseur);
    }

    @Override
    public void envoyer(String numero, String texte) {
        client.envoyer(numero, texte);
    }
}
