package sn.agricol.commande;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consultation_dossier")
public class ConsultationDossier {

    @Id
    private UUID id;

    @Column(name = "commande_id", nullable = false)
    private UUID commandeId;

    @Column(name = "admin_id", nullable = false)
    private UUID adminId;

    @Column(name = "consultee_le", nullable = false)
    private Instant consulteeLe;

    protected ConsultationDossier() {}

    public ConsultationDossier(UUID commandeId, UUID adminId) {
        this.id = UUID.randomUUID();
        this.commandeId = commandeId;
        this.adminId = adminId;
        this.consulteeLe = Instant.now();
    }

    public UUID commandeId() { return commandeId; }
    public UUID adminId() { return adminId; }
    public Instant consulteeLe() { return consulteeLe; }
}
