package sn.agricol.notification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.springframework.stereotype.Component;
import sn.agricol.shared.NumeroTelephone;

@Component
public class JournalSms {

    private static final int CAPACITE = 300;

    private final Deque<MessageSms> messages = new ConcurrentLinkedDeque<>();

    public void sortant(NumeroTelephone destinataire, String texte) {
        ajouter(new MessageSms(Instant.now(), destinataire.format(), false, texte));
    }

    public void entrant(NumeroTelephone expediteur, String texte) {
        ajouter(new MessageSms(Instant.now(), expediteur.format(), true, texte));
    }

    public List<MessageSms> echanges(String numero) {
        List<MessageSms> echanges = new ArrayList<>();
        for (MessageSms message : messages) {
            if (message.numero().equals(numero)) {
                echanges.add(message);
            }
        }
        return echanges;
    }

    private void ajouter(MessageSms message) {
        messages.addLast(message);
        while (messages.size() > CAPACITE) {
            messages.pollFirst();
        }
    }
}
