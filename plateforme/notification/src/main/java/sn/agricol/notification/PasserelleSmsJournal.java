package sn.agricol.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import sn.agricol.shared.NumeroTelephone;

@Component
@ConditionalOnProperty(name = "agricol.evenements.relais", havingValue = "journal", matchIfMissing = true)
public class PasserelleSmsJournal {

    private static final Logger JOURNAL = LoggerFactory.getLogger(PasserelleSmsJournal.class);

    private final JournalSms journalSms;

    public PasserelleSmsJournal(JournalSms journalSms) {
        this.journalSms = journalSms;
    }

    public void livrer(NumeroTelephone destinataire, String message) {
        JOURNAL.debug("SMS -> {} ({} caracteres) : {}", destinataire.format(), message.length(), message);
        journalSms.sortant(destinataire, message);
    }
}
