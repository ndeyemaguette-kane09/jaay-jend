package sn.agricol.messagerie;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.shared.evenement.SmsDemande;

@Service
public class ServiceEnvoiSms {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ServiceEnvoiSms.class);

    private final DepotSmsEnvoyes depot;
    private final PasserelleOperateur passerelle;

    public ServiceEnvoiSms(DepotSmsEnvoyes depot, PasserelleOperateur passerelle) {
        this.depot = depot;
        this.passerelle = passerelle;
    }

    @Transactional
    public boolean envoyer(SmsDemande demande) {
        if (depot.existsById(demande.demandeId())) {
            JOURNAL.info("demande {} déjà servie, doublon ignoré", demande.demandeId());
            return false;
        }
        passerelle.envoyer(demande.destinataire(), demande.texte());
        depot.save(new SmsEnvoye(demande.demandeId(), demande.destinataire(), demande.texte(), Instant.now()));
        return true;
    }
}
