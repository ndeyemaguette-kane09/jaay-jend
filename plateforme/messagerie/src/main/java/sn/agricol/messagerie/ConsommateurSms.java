package sn.agricol.messagerie;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import sn.agricol.shared.evenement.SmsDemande;

@Component
public class ConsommateurSms {

    private final ServiceEnvoiSms service;
    private final ObjectMapper convertisseur;

    public ConsommateurSms(ServiceEnvoiSms service, ObjectMapper convertisseur) {
        this.service = service;
        this.convertisseur = convertisseur;
    }

    @RabbitListener(queues = ConfigurationFiles.FILE_SMS)
    public void recevoir(Message message) throws IOException {
        service.envoyer(convertisseur.readValue(message.getBody(), SmsDemande.class));
    }
}
