package sn.agricol.commande;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotConsultations extends JpaRepository<ConsultationDossier, UUID> {

    List<ConsultationDossier> findTop10ByCommandeIdOrderByConsulteeLeDesc(UUID commandeId);
}
