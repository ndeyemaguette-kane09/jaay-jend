package sn.agricol.marche;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import sn.agricol.shared.Filiere;

public interface DepotBesoins extends JpaRepository<Besoin, UUID> {

    List<Besoin> findByStatutOrderByCreeLeDesc(StatutBesoin statut);

    List<Besoin> findByFiliereAndStatut(Filiere filiere, StatutBesoin statut);

    List<Besoin> findByAcheteurIdAndStatutOrderByCreeLeDesc(UUID acheteurId, StatutBesoin statut);

    Optional<Besoin> findByCode(String code);

    boolean existsByCode(String code);
}
