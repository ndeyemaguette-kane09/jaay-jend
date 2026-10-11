package sn.agricol.notification;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotTachesAppel extends JpaRepository<TacheAppel, UUID> {

    List<TacheAppel> findByTraiteeLeIsNullOrderByCreeeLeAsc();

    List<TacheAppel> findTop10ByTraiteeLeIsNotNullOrderByTraiteeLeDesc();
}
