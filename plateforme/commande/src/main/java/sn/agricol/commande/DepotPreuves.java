package sn.agricol.commande;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotPreuves extends JpaRepository<PreuveLivraison, UUID> {

    List<PreuveLivraison> findByCommandeIdOrderByDeposeeLeAsc(UUID commandeId);

    Optional<PreuveLivraison> findByIdAndCommandeId(UUID id, UUID commandeId);
}
