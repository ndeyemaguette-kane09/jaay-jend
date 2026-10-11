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
import sn.agricol.commande.domaine.Reglement;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;

@Entity
@Table(name = "commande")
public class Commande {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String reference;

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

    @Column(name = "montant_initial", nullable = false)
    private BigDecimal montantInitial;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutCommande statut;

    @Column(name = "confirmee_le", nullable = false)
    private Instant confirmeeLe;

    @Column(name = "transport_affecte_le")
    private Instant transportAffecteLe;

    @Column(name = "transporteur_id")
    private UUID transporteurId;

    @Column(name = "livree_le")
    private Instant livreeLe;

    @Column(name = "constatee_le")
    private Instant constateeLe;

    @Column(name = "fin_delai_contestation")
    private Instant finDelaiContestation;

    @Column(name = "poids_conforme_kg")
    private BigDecimal poidsConformeKg;

    @Column(name = "poids_rebute_kg")
    private BigDecimal poidsRebuteKg;

    @Column(name = "montant_du")
    private BigDecimal montantDu;

    @Column(name = "taux_conformite")
    private BigDecimal tauxConformite;

    @Column(name = "motif_contestation")
    private String motifContestation;

    @Column(name = "motif_arbitrage")
    private String motifArbitrage;

    @Column(name = "arbitree_le")
    private Instant arbitreeLe;

    @Column(name = "motif_annulation")
    private String motifAnnulation;

    @Column(name = "soldee_le")
    private Instant soldeeLe;

    protected Commande() {}

    public Commande(String reference, Proposition proposition) {
        this.id = UUID.randomUUID();
        this.reference = reference;
        this.besoinId = proposition.besoinId();
        this.offreId = proposition.offreId();
        this.acheteurId = proposition.acheteurId();
        this.producteurId = proposition.producteurId();
        this.quantiteKg = proposition.quantite().valeur();
        this.prixParKg = proposition.prixParKg().valeur();
        this.montantInitial = proposition.montant().valeur();
        this.statut = StatutCommande.CONFIRMEE;
        this.confirmeeLe = Instant.now();
    }

    public UUID id() { return id; }
    public String reference() { return reference; }
    public UUID besoinId() { return besoinId; }
    public UUID offreId() { return offreId; }
    public UUID acheteurId() { return acheteurId; }
    public UUID producteurId() { return producteurId; }
    public UUID transporteurId() { return transporteurId; }
    public Kilogrammes quantite() { return Kilogrammes.de(quantiteKg); }
    public Fcfa prixParKg() { return Fcfa.de(prixParKg); }
    public Fcfa montantInitial() { return Fcfa.de(montantInitial); }
    public StatutCommande statut() { return statut; }
    public Instant confirmeeLe() { return confirmeeLe; }
    public Instant livreeLe() { return livreeLe; }
    public Instant constateeLe() { return constateeLe; }
    public Instant finDelaiContestation() { return finDelaiContestation; }
    public Instant soldeeLe() { return soldeeLe; }
    public String motifContestation() { return motifContestation; }
    public String motifArbitrage() { return motifArbitrage; }
    public String motifAnnulation() { return motifAnnulation; }

    public Kilogrammes poidsConforme() {
        return poidsConformeKg == null ? null : Kilogrammes.de(poidsConformeKg);
    }

    public Kilogrammes poidsRebute() {
        return poidsRebuteKg == null ? null : Kilogrammes.de(poidsRebuteKg);
    }

    public Fcfa montantDu() { return montantDu == null ? null : Fcfa.de(montantDu); }

    public BigDecimal tauxConformite() { return tauxConformite; }

    public void affecterTransport(UUID transporteurId) {
        exiger(StatutCommande.CONFIRMEE, "affecter un transport");
        this.transporteurId = transporteurId;
        this.statut = StatutCommande.TRANSPORT_AFFECTE;
        this.transportAffecteLe = Instant.now();
    }

    public void reaffecterTransport(UUID transporteurId) {
        exiger(StatutCommande.TRANSPORT_AFFECTE, "changer de transporteur");
        this.transporteurId = transporteurId;
        this.transportAffecteLe = Instant.now();
    }

    public void declarerLivree() {
        exiger(StatutCommande.TRANSPORT_AFFECTE, "déclarer la livraison");
        this.statut = StatutCommande.LIVREE;
        this.livreeLe = Instant.now();
    }

    public void constaterReception(Reglement reglement, Instant finDelai) {
        exiger(StatutCommande.LIVREE, "constater la réception");
        appliquer(reglement);
        this.statut = StatutCommande.RECEPTION_CONSTATEE;
        this.constateeLe = Instant.now();
        this.finDelaiContestation = finDelai;
    }

    public void contester(String motif) {
        exiger(StatutCommande.RECEPTION_CONSTATEE, "contester");
        this.statut = StatutCommande.CONTESTEE;
        this.motifContestation = motif;
    }

    public void arbitrer(Reglement reglement, String motif) {
        exiger(StatutCommande.CONTESTEE, "arbitrer");
        appliquer(reglement);
        this.motifArbitrage = motif;
        this.arbitreeLe = Instant.now();
        this.statut = StatutCommande.SOLDEE;
        this.soldeeLe = Instant.now();
    }

    public void solder() {
        if (statut != StatutCommande.RECEPTION_CONSTATEE) {
            throw new IllegalStateException("commande " + reference + " non soldable (" + statut + ")");
        }
        this.statut = StatutCommande.SOLDEE;
        this.soldeeLe = Instant.now();
    }

    public boolean annulationPenalisee() { return !statut.annulationSansPenalite(); }

    public void annuler(String motif) {
        if (!statut.annulable()) {
            throw new IllegalStateException("commande " + reference + " non annulable (" + statut + ")");
        }
        this.statut = StatutCommande.ANNULEE;
        this.motifAnnulation = motif;
    }

    private void appliquer(Reglement reglement) {
        this.poidsConformeKg = reglement.poidsConforme().valeur();
        this.poidsRebuteKg = reglement.poidsRebute().valeur();
        this.montantDu = reglement.montantDu().valeur();
        this.tauxConformite = reglement.tauxConformite();
    }

    private void exiger(StatutCommande attendu, String action) {
        if (statut != attendu) {
            throw new IllegalStateException(
                    "impossible de " + action + " : commande " + reference + " au statut " + statut);
        }
    }
}
