package sn.agricol.shared.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.shared.evenement.Evenement;

@Component
public class PublicateurEvenements {

    private final DepotMessagesSortants depot;
    private final ObjectMapper convertisseur;

    public PublicateurEvenements(DepotMessagesSortants depot, ObjectMapper convertisseur) {
        this.depot = depot;
        this.convertisseur = convertisseur;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publier(Evenement evenement) {
        try {
            String charge = convertisseur.writeValueAsString(evenement);
            depot.save(new MessageSortant(evenement.nom(), charge, evenement.survenuLe()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("evenement non serialisable : " + evenement.nom(), e);
        }
    }
}
