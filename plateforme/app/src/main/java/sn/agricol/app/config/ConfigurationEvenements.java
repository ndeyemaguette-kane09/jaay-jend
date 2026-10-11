package sn.agricol.app.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "agricol.evenements.relais", havingValue = "rabbit")
public class ConfigurationEvenements {

    public static final String ECHANGE = "agricol.evenements";

    @Bean
    public TopicExchange echangeEvenements() {
        return new TopicExchange(ECHANGE, true, false);
    }
}
