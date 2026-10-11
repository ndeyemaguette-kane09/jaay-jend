package sn.agricol.notification;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServiceNotifications {

    private final DepotNotifications depot;

    public ServiceNotifications(DepotNotifications depot) {
        this.depot = depot;
    }

    @Transactional
    public void creer(UUID destinataireId, String texte, String lien) {
        depot.save(new Notification(destinataireId, texte, lien));
    }

    @Transactional(readOnly = true)
    public long nonLues(UUID destinataireId) {
        return depot.countByDestinataireIdAndLueFalse(destinataireId);
    }

    @Transactional(readOnly = true)
    public List<Notification> recentes(UUID destinataireId) {
        return depot.findTop50ByDestinataireIdOrderByCreeeLeDesc(destinataireId);
    }

    @Transactional
    public void toutMarquerLu(UUID destinataireId) {
        for (Notification notification : depot.findByDestinataireIdAndLueFalse(destinataireId)) {
            notification.marquerLue();
        }
    }
}
