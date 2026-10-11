package sn.agricol.notification;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServiceAppels {

    private final DepotTachesAppel depot;

    public ServiceAppels(DepotTachesAppel depot) {
        this.depot = depot;
    }

    @Transactional
    public void creer(UUID producteurId, String message, String codeProposition) {
        depot.save(new TacheAppel(producteurId, message, codeProposition));
    }

    @Transactional(readOnly = true)
    public List<TacheAppel> aPasser() {
        return depot.findByTraiteeLeIsNullOrderByCreeeLeAsc();
    }

    @Transactional(readOnly = true)
    public List<TacheAppel> recentes() {
        return depot.findTop10ByTraiteeLeIsNotNullOrderByTraiteeLeDesc();
    }

    @Transactional(readOnly = true)
    public TacheAppel parId(UUID tacheId) {
        return depot.findById(tacheId)
                .orElseThrow(() -> new IllegalArgumentException("appel inconnu : " + tacheId));
    }

    @Transactional
    public void cloturer(UUID tacheId, UUID agentId, String decision, String note, boolean luAuProducteur) {
        parId(tacheId).cloturer(agentId, decision, note, luAuProducteur);
    }
}
