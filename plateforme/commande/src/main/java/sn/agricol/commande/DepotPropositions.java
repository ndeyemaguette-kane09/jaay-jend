package sn.agricol.commande;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotPropositions extends JpaRepository<Proposition, UUID> {

    Optional<Proposition> findByCode(String code);

    List<Proposition> findByProducteurIdAndStatut(UUID producteurId, StatutProposition statut);

    List<Proposition> findByProducteurIdAndStatutOrderByEnvoyeeLeDesc(UUID producteurId, StatutProposition statut);

    List<Proposition> findByBesoinIdOrderByEnvoyeeLeDesc(UUID besoinId);
}
