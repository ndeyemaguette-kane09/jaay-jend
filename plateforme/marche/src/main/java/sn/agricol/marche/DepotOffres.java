package sn.agricol.marche;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import sn.agricol.shared.Filiere;

public interface DepotOffres extends JpaRepository<Offre, UUID> {

    Optional<Offre> findByReference(String reference);

    List<Offre> findByFiliereAndStatut(Filiere filiere, StatutOffre statut);

    List<Offre> findByStatutOrderByCreeLeDesc(StatutOffre statut);

    List<Offre> findByProducteurIdOrderByCreeLeDesc(UUID producteurId);

    List<Offre> findByBesoinIdOrderByCreeLeDesc(UUID besoinId);

    List<Offre> findByProducteurIdAndBesoinId(UUID producteurId, UUID besoinId);
}
