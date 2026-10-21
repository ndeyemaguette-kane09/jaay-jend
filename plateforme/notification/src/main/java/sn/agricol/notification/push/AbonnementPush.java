package sn.agricol.notification.push;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "abonnement_push")
public class AbonnementPush {

    @Id
    private UUID id;

    @Column(name = "acteur_id", nullable = false)
    private UUID acteurId;

    @Column(name = "point_terminaison", nullable = false, unique = true, length = 1000)
    private String pointTerminaison;

    @Column(name = "cle_p256dh", nullable = false)
    private String cleP256dh;

    @Column(name = "cle_auth", nullable = false)
    private String cleAuth;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    protected AbonnementPush() {}

    public AbonnementPush(UUID acteurId, String pointTerminaison, String cleP256dh, String cleAuth) {
        this.id = UUID.randomUUID();
        this.acteurId = acteurId;
        this.pointTerminaison = pointTerminaison;
        this.cleP256dh = cleP256dh;
        this.cleAuth = cleAuth;
        this.creeLe = Instant.now();
    }

    public UUID id() { return id; }
    public UUID acteurId() { return acteurId; }
    public String pointTerminaison() { return pointTerminaison; }
    public String cleP256dh() { return cleP256dh; }
    public String cleAuth() { return cleAuth; }

    public void rattacher(UUID acteurId, String cleP256dh, String cleAuth) {
        this.acteurId = acteurId;
        this.cleP256dh = cleP256dh;
        this.cleAuth = cleAuth;
    }
}
