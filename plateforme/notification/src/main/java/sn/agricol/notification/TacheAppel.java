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
@Table(name = "tache_appel")
public class TacheAppel {

    private static final DateTimeFormatter QUAND = DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm")
            .withZone(ZoneId.of("Africa/Dakar"));

    @Id
    private UUID id;

    @Column(name = "producteur_id", nullable = false)
    private UUID producteurId;

    @Column(nullable = false)
    private String message;

    @Column(name = "code_proposition")
    private String codeProposition;

    @Column(name = "creee_le", nullable = false)
    private Instant creeeLe;

    @Column(name = "traitee_le")
    private Instant traiteeLe;

    @Column(name = "traitee_par")
    private UUID traiteePar;

    private String decision;

    private String note;

    @Column(name = "lu_au_producteur", nullable = false)
    private boolean luAuProducteur;

    protected TacheAppel() {}

    public TacheAppel(UUID producteurId, String message, String codeProposition) {
        this.id = UUID.randomUUID();
        this.producteurId = producteurId;
        this.message = message;
        this.codeProposition = codeProposition;
        this.creeeLe = Instant.now();
    }

    public UUID id() { return id; }
    public UUID producteurId() { return producteurId; }
    public String message() { return message; }
    public String codeProposition() { return codeProposition; }
    public UUID traiteePar() { return traiteePar; }
    public String decision() { return decision; }
    public String note() { return note; }
    public boolean luAuProducteur() { return luAuProducteur; }
    public boolean traitee() { return traiteeLe != null; }
    public String quand() { return QUAND.format(creeeLe); }
    public String quandTraitee() { return traiteeLe == null ? "" : QUAND.format(traiteeLe); }

    public void cloturer(UUID agentId, String decision, String note, boolean luAuProducteur) {
        if (traiteeLe != null) {
            throw new IllegalStateException("cet appel a déjà été traité");
        }
        this.traiteeLe = Instant.now();
        this.traiteePar = agentId;
        this.decision = decision;
        this.note = note == null || note.isBlank() ? null : note.strip();
        this.luAuProducteur = luAuProducteur;
    }
}
