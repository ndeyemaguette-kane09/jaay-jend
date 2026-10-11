package sn.agricol.commande;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotCommandes extends JpaRepository<Commande, UUID> {

    Optional<Commande> findByReference(String reference);

    List<Commande> findByStatutOrderByConfirmeeLeDesc(StatutCommande statut);

    List<Commande> findByStatutAndFinDelaiContestationBefore(StatutCommande statut, Instant instant);

    List<Commande> findAllByOrderByConfirmeeLeDesc();

    List<Commande> findByAcheteurIdOrderByConfirmeeLeDesc(UUID acheteurId);

    List<Commande> findByTransporteurIdOrderByConfirmeeLeDesc(UUID transporteurId);

    List<Commande> findByProducteurIdOrderByConfirmeeLeDesc(UUID producteurId);
}
