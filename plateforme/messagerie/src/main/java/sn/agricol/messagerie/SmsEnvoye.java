package sn.agricol.messagerie;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sms_envoye")
public class SmsEnvoye {

    @Id
    @Column(name = "demande_id")
    private UUID demandeId;

    @Column(nullable = false, length = 20)
    private String destinataire;

    @Column(nullable = false, length = 1000)
    private String texte;

    @Column(name = "envoye_le", nullable = false)
    private Instant envoyeLe;

    protected SmsEnvoye() {}

    public SmsEnvoye(UUID demandeId, String destinataire, String texte, Instant envoyeLe) {
        this.demandeId = demandeId;
        this.destinataire = destinataire;
        this.texte = texte;
        this.envoyeLe = envoyeLe;
    }

    public UUID demandeId() { return demandeId; }
    public String destinataire() { return destinataire; }
    public String texte() { return texte; }
    public Instant envoyeLe() { return envoyeLe; }
}
