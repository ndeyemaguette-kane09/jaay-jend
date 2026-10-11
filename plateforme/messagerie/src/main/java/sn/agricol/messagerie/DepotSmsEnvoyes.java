package sn.agricol.messagerie;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotSmsEnvoyes extends JpaRepository<SmsEnvoye, UUID> {
}
