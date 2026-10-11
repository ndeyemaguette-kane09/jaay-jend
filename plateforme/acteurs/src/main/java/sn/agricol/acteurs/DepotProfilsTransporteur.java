package sn.agricol.acteurs;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotProfilsTransporteur extends JpaRepository<ProfilTransporteur, UUID> {}
