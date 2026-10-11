package sn.agricol.app.outbox;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.app.config.ConfigurationEvenements;
import sn.agricol.shared.outbox.DepotMessagesSortants;
import sn.agricol.shared.outbox.MessageSortant;

@Component
@ConditionalOnProperty(name = "agricol.evenements.relais", havingValue = "rabbit")
public class RelaisOutbox {

    private static final Logger JOURNAL = LoggerFactory.getLogger(RelaisOutbox.class);
    private static final int LOT = 50;

    private final DepotMessagesSortants depot;
    private final RabbitTemplate rabbit;

    public RelaisOutbox(DepotMessagesSortants depot, RabbitTemplate rabbit) {
        this.depot = depot;
        this.rabbit = rabbit;
    }

    @Scheduled(fixedDelayString = "${agricol.outbox.intervalle-ms:2000}")
    @Transactional
    public void relayer() {
        List<MessageSortant> aPublier = depot.findByPublieLeIsNullOrderBySurvenuLeAsc(Limit.of(LOT));
        for (MessageSortant message : aPublier) {
            try {
                rabbit.convertAndSend(ConfigurationEvenements.ECHANGE, message.nomEvenement(),
                        message.chargeUtile(), donnees -> {
                            donnees.getMessageProperties().setMessageId(message.id().toString());
                            donnees.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                            donnees.getMessageProperties().setContentType("application/json");
                            return donnees;
                        });
                message.marquerPublie(Instant.now());
            } catch (RuntimeException e) {
                message.marquerEchec();
                JOURNAL.warn("publication impossible pour {} (tentative {})",
                        message.nomEvenement(), message.tentatives(), e);
            }
        }
    }
}
