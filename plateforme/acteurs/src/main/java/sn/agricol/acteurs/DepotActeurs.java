package sn.agricol.acteurs;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotActeurs extends JpaRepository<Acteur, UUID> {

    Optional<Acteur> findByTelephone(String telephone);

    List<Acteur> findByRole(Role role);

    List<Acteur> findByStatutCompteOrderByCreeLeAsc(StatutCompte statutCompte);

    long countByStatutCompte(StatutCompte statutCompte);
}
