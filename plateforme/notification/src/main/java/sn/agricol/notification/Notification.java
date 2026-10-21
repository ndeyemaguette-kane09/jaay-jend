package sn.agricol.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Entity
@Table(name = "notification")
public class Notification {

    private static final DateTimeFormatter QUAND = DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm")
            .withZone(ZoneId.of("Africa/Dakar"));

    @Id
    private UUID id;

    @Column(name = "destinataire_id", nullable = false)
    private UUID destinataireId;

    @Column(nullable = false)
    private String texte;

    private String lien;

    @Column(name = "creee_le", nullable = false)
    private Instant creeeLe;

    @Column(nullable = false)
    private boolean lue;

    @Column(name = "push_traite_le")
    private Instant pushTraiteLe;

    protected Notification() {}

    public Notification(UUID destinataireId, String texte, String lien) {
        this.id = UUID.randomUUID();
        this.destinataireId = destinataireId;
        this.texte = texte;
        this.lien = lien;
        this.creeeLe = Instant.now();
        this.lue = false;
    }

    public UUID id() { return id; }
    public UUID destinataireId() { return destinataireId; }
    public String texte() { return texte; }
    public String lien() { return lien; }
    public boolean lue() { return lue; }
    public Instant creeeLe() { return creeeLe; }
    public String quand() { return QUAND.format(creeeLe); }

    public void marquerLue() { this.lue = true; }

    public void marquerPushTraite(Instant maintenant) { this.pushTraiteLe = maintenant; }
}
