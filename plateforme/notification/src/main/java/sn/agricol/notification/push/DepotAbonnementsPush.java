package sn.agricol.notification.push;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotAbonnementsPush extends JpaRepository<AbonnementPush, UUID> {

    List<AbonnementPush> findByActeurId(UUID acteurId);

    Optional<AbonnementPush> findByPointTerminaison(String pointTerminaison);
}
