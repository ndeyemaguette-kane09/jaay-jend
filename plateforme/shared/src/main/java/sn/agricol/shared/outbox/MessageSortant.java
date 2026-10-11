package sn.agricol.shared.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "message_sortant")
public class MessageSortant {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "nom_evenement", nullable = false)
    private String nomEvenement;

    @Column(name = "charge_utile", nullable = false, columnDefinition = "text")
    private String chargeUtile;

    @Column(name = "survenu_le", nullable = false)
    private Instant survenuLe;

    @Column(name = "publie_le")
    private Instant publieLe;

    @Column(name = "tentatives", nullable = false)
    private int tentatives;

    protected MessageSortant() {}

    public MessageSortant(String nomEvenement, String chargeUtile, Instant survenuLe) {
        this.id = UUID.randomUUID();
        this.nomEvenement = nomEvenement;
        this.chargeUtile = chargeUtile;
        this.survenuLe = survenuLe;
        this.tentatives = 0;
    }

    public UUID id() { return id; }
    public String nomEvenement() { return nomEvenement; }
    public String chargeUtile() { return chargeUtile; }
    public Instant survenuLe() { return survenuLe; }
    public Instant publieLe() { return publieLe; }
    public int tentatives() { return tentatives; }

    public void marquerPublie(Instant instant) { this.publieLe = instant; }

    public void marquerEchec() { this.tentatives++; }
}
