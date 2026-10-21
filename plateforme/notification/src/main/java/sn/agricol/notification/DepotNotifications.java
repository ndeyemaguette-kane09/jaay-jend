package sn.agricol.notification;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotNotifications extends JpaRepository<Notification, UUID> {

    long countByDestinataireIdAndLueFalse(UUID destinataireId);

    List<Notification> findTop50ByDestinataireIdOrderByCreeeLeDesc(UUID destinataireId);

    List<Notification> findByDestinataireIdAndLueFalse(UUID destinataireId);

    List<Notification> findTop50ByPushTraiteLeIsNullOrderByCreeeLeAsc();
}
