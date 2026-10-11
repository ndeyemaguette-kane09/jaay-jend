package sn.agricol.app.transaction;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sn.agricol.commande.Commande;

@Component
public class SoldeurCommandes {

    private static final Logger JOURNAL = LoggerFactory.getLogger(SoldeurCommandes.class);

    private final ServiceTransaction serviceTransaction;

    public SoldeurCommandes(ServiceTransaction serviceTransaction) {
        this.serviceTransaction = serviceTransaction;
    }

    @Scheduled(fixedDelayString = "${agricol.solde.intervalle-ms:60000}")
    public void solder() {
        List<Commande> soldees = serviceTransaction.solderCeQuiEstEchu();
        if (!soldees.isEmpty()) {
            JOURNAL.info("{} commande(s) soldée(s) par expiration du délai de contestation",
                    soldees.size());
        }
    }
}
