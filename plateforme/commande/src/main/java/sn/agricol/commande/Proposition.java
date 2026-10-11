package sn.agricol.commande;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;

@Entity
@Table(name = "proposition")
public class Proposition {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(name = "besoin_id", nullable = false)
    private UUID besoinId;

    @Column(name = "offre_id", nullable = false)
    private UUID offreId;

    @Column(name = "acheteur_id", nullable = false)
    private UUID acheteurId;

    @Column(name = "producteur_id", nullable = false)
    private UUID producteurId;

    @Column(name = "quantite_kg", nullable = false)
    private BigDecimal quantiteKg;

    @Column(name = "prix_par_kg", nullable = false)
    private BigDecimal prixParKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutProposition statut;

    @Column(name = "envoyee_le", nullable = false)
    private Instant envoyeeLe;

    @Column(name = "repondue_le")
    private Instant repondueLe;

    protected Proposition() {}

    public Proposition(String code, UUID besoinId, UUID offreId, UUID acheteurId, UUID producteurId,
                       Kilogrammes quantite, Fcfa prixParKg) {
        this.id = UUID.randomUUID();
        this.code = code;
        this.besoinId = besoinId;
        this.offreId = offreId;
        this.acheteurId = acheteurId;
        this.producteurId = producteurId;
        this.quantiteKg = quantite.valeur();
        this.prixParKg = prixParKg.valeur();
        this.statut = StatutProposition.ENVOYEE;
        this.envoyeeLe = Instant.now();
    }

    public UUID id() { return id; }
    public String code() { return code; }
    public UUID besoinId() { return besoinId; }
    public UUID offreId() { return offreId; }
    public UUID acheteurId() { return acheteurId; }
    public UUID producteurId() { return producteurId; }
    public Kilogrammes quantite() { return Kilogrammes.de(quantiteKg); }
    public Fcfa prixParKg() { return Fcfa.de(prixParKg); }
    public StatutProposition statut() { return statut; }
    public Instant envoyeeLe() { return envoyeeLe; }

    public Fcfa montant() { return quantite().valorise(prixParKg()); }

    public void accepter() {
        exigerEnAttente();
        this.statut = StatutProposition.ACCEPTEE;
        this.repondueLe = Instant.now();
    }

    public void refuser() {
        exigerEnAttente();
        this.statut = StatutProposition.REFUSEE;
        this.repondueLe = Instant.now();
    }

    public void expirer() {
        if (statut == StatutProposition.ENVOYEE) {
            this.statut = StatutProposition.EXPIREE;
            this.repondueLe = Instant.now();
        }
    }

    public void exigerProducteurDestinataire(UUID producteurId) {
        if (!this.producteurId.equals(producteurId)) {
            throw new IllegalArgumentException("cette proposition ne vous est pas destinée");
        }
    }

    private void exigerEnAttente() {
        if (statut != StatutProposition.ENVOYEE) {
            throw new IllegalStateException("proposition " + code + " déjà traitée (" + statut + ")");
        }
    }
}
