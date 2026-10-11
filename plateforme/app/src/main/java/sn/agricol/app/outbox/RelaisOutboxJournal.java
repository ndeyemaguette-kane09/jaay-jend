package sn.agricol.app.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.notification.PasserelleSmsJournal;
import sn.agricol.notification.android.ClientSmsGatewayAndroid;
import sn.agricol.shared.NumeroTelephone;
import sn.agricol.shared.evenement.SmsDemande;
import sn.agricol.shared.outbox.DepotMessagesSortants;
import sn.agricol.shared.outbox.MessageSortant;

@Component
@ConditionalOnProperty(name = "agricol.evenements.relais", havingValue = "journal", matchIfMissing = true)
public class RelaisOutboxJournal {

    private static final Logger JOURNAL = LoggerFactory.getLogger(RelaisOutboxJournal.class);
    private static final int LOT = 50;
    private static final Duration ABANDON_TELEPHONE = Duration.ofMinutes(10);

    private final DepotMessagesSortants depot;
    private final PasserelleSmsJournal passerelleSms;
    private final Optional<ClientSmsGatewayAndroid> telephone;
    private final ObjectMapper convertisseur;

    public RelaisOutboxJournal(DepotMessagesSortants depot, PasserelleSmsJournal passerelleSms,
                               Optional<ClientSmsGatewayAndroid> telephone, ObjectMapper convertisseur) {
        this.depot = depot;
        this.passerelleSms = passerelleSms;
        this.telephone = telephone;
        this.convertisseur = convertisseur;
    }

    @Scheduled(fixedDelayString = "${agricol.outbox.intervalle-ms:2000}")
    @Transactional
    public void relayer() {
        List<MessageSortant> aPublier = depot.findByPublieLeIsNullOrderBySurvenuLeAsc(Limit.of(LOT));
        for (MessageSortant message : aPublier) {
            if (SmsDemande.NOM.equals(message.nomEvenement())) {
                if (!livrerSms(message)) {
                    continue;
                }
            } else {
                JOURNAL.info("évènement {} : {}", message.nomEvenement(), message.chargeUtile());
            }
            message.marquerPublie(Instant.now());
        }
    }

    private boolean livrerSms(MessageSortant message) {
        SmsDemande demande;
        try {
            demande = convertisseur.readValue(message.chargeUtile(), SmsDemande.class);
        } catch (IOException e) {
            JOURNAL.warn("SMS {} illisible, abandonné", message.id(), e);
            return true;
        }
        if (telephone.isPresent()) {
            try {
                telephone.get().envoyer(demande.destinataire(), demande.texte());
            } catch (IllegalStateException e) {
                message.marquerEchec();
                if (Instant.now().isBefore(message.survenuLe().plus(ABANDON_TELEPHONE))) {
                    if (message.tentatives() == 1 || message.tentatives() % 20 == 0) {
                        JOURNAL.warn("SMS {} pas encore parti (essai {}) : {}", message.id(), message.tentatives(),
                                e.getMessage());
                    }
                    return false;
                }
                JOURNAL.error("SMS {} abandonné après {} essais : {}", message.id(), message.tentatives(), e.getMessage());
            }
        }
        try {
            passerelleSms.livrer(NumeroTelephone.de(demande.destinataire()), demande.texte());
        } catch (RuntimeException e) {
            JOURNAL.warn("SMS {} non affiché dans le simulateur", message.id(), e);
        }
        return true;
    }
}
