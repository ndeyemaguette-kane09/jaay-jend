package sn.agricol.app.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.agricol.notification.android.ClientSmsGatewayAndroid;

@Configuration
@ConditionalOnExpression("!'${agricol.sms.android.url:}'.isBlank()")
public class ConfigurationSmsAndroid {

    @Bean
    public ClientSmsGatewayAndroid clientSmsGatewayAndroid(@Value("${agricol.sms.android.url}") String url,
                                                           @Value("${agricol.sms.android.utilisateur:}") String utilisateur,
                                                           @Value("${agricol.sms.android.mot-de-passe:}") String motDePasse,
                                                           ObjectMapper convertisseur) {
        return new ClientSmsGatewayAndroid(url, utilisateur, motDePasse, convertisseur);
    }
}
