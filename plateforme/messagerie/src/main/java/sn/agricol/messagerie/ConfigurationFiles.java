package sn.agricol.messagerie;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.agricol.shared.evenement.SmsDemande;

@Configuration
public class ConfigurationFiles {

    public static final String ECHANGE = "agricol.evenements";
    public static final String ECHANGE_ECHECS = "agricol.echecs";
    public static final String FILE_SMS = "messagerie.sms";
    public static final String FILE_SMS_ECHECS = "messagerie.sms.echecs";

    @Bean
    public TopicExchange echangeEvenements() {
        return new TopicExchange(ECHANGE, true, false);
    }

    @Bean
    public DirectExchange echangeEchecs() {
        return new DirectExchange(ECHANGE_ECHECS, true, false);
    }

    @Bean
    public Queue fileSms() {
        return QueueBuilder.durable(FILE_SMS)
                .deadLetterExchange(ECHANGE_ECHECS)
                .deadLetterRoutingKey(FILE_SMS_ECHECS)
                .build();
    }

    @Bean
    public Queue fileSmsEchecs() {
        return QueueBuilder.durable(FILE_SMS_ECHECS).build();
    }

    @Bean
    public Binding liaisonSms() {
        return BindingBuilder.bind(fileSms()).to(echangeEvenements()).with(SmsDemande.NOM);
    }

    @Bean
    public Binding liaisonSmsEchecs() {
        return BindingBuilder.bind(fileSmsEchecs()).to(echangeEchecs()).with(FILE_SMS_ECHECS);
    }
}
