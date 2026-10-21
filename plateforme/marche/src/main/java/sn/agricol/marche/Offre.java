package sn.agricol.marche;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import sn.agricol.marche.domaine.Lieu;
import sn.agricol.marche.domaine.Peremption;
import sn.agricol.marche.domaine.PropositionOffre;
import sn.agricol.shared.Contenant;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;

@Entity
@Table(name = "offre")
public class Offre implements PropositionOffre {

    @Id
    private UUID id;

    @Column(name = "reference", nullable = false, unique = true)
    private String reference;

    @Column(name = "producteur_id", nullable = false)
    private UUID producteurId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Filiere filiere;

    @Column(name = "quantite_kg", nullable = false)
    private BigDecimal quantiteKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Qualite qualite;

    @Column(name = "prix_par_kg", nullable = false)
    private BigDecimal prixParKg;

    @Column(name = "disponible_le", nullable = false)
    private LocalDate disponibleLe;

    @Column(name = "lieu_nom", nullable = false)
    private String lieuNom;

    @Column(name = "lieu_latitude", nullable = false)
    private double lieuLatitude;

    @Column(name = "lieu_longitude", nullable = false)
    private double lieuLongitude;

    @Column(name = "indice_fiabilite", nullable = false)
    private int indiceFiabilite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutOffre statut;

    @Column(name = "canal", nullable = false)
    private String canal;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    @Column(name = "alerte_peremption_le")
    private Instant alertePeremptionLe;

    @Column(name = "besoin_id")
    private UUID besoinId;

    @Column(name = "photo")
    private String photo;

    @Enumerated(EnumType.STRING)
    @Column(name = "contenant")
    private Contenant contenant;

    @Column(name = "poids_contenant_kg")
    private BigDecimal poidsContenantKg;

    @Column(name = "reponse_refusee", nullable = false)
    private boolean reponseRefusee;

    protected Offre() {}

    public Offre(String reference, UUID producteurId, Filiere filiere, Kilogrammes quantite, Qualite qualite,
                 Fcfa prixParKg, LocalDate disponibleLe, Lieu lieuEnlevement, int indiceFiabilite, String canal) {
        this.id = UUID.randomUUID();
        this.reference = reference;
        this.producteurId = producteurId;
        this.filiere = filiere;
        this.quantiteKg = quantite.valeur();
        this.qualite = qualite;
        this.prixParKg = prixParKg.valeur();
        this.disponibleLe = disponibleLe;
        this.lieuNom = lieuEnlevement.nom();
        this.lieuLatitude = lieuEnlevement.latitude();
        this.lieuLongitude = lieuEnlevement.longitude();
        this.indiceFiabilite = indiceFiabilite;
        this.statut = StatutOffre.DISPONIBLE;
        this.canal = canal;
        this.creeLe = Instant.now();
    }

    public UUID id() { return id; }
    public UUID producteurId() { return producteurId; }
    public StatutOffre statut() { return statut; }
    public String canal() { return canal; }
    public Instant creeLe() { return creeLe; }

    public void reserver() {
        if (statut != StatutOffre.DISPONIBLE) {
            throw new IllegalStateException("offre non disponible : " + reference);
        }
        this.statut = StatutOffre.RESERVEE;
    }

    public void liberer() { this.statut = StatutOffre.DISPONIBLE; }

    public LocalDate aVendreAvant() { return Peremption.limite(filiere, disponibleLe); }

    public Peremption.Etat peremption(LocalDate aujourdHui) { return Peremption.etat(filiere, disponibleLe, aujourdHui); }

    public boolean alertePeremptionEnvoyee() { return alertePeremptionLe != null; }

    public void noterAlertePeremption(Instant maintenant) { this.alertePeremptionLe = maintenant; }

    public void perimer() {
        if (statut != StatutOffre.DISPONIBLE) {
            throw new IllegalStateException("seule une offre disponible peut être retirée pour péremption");
        }
        this.statut = StatutOffre.PERIMEE;
    }

    public UUID besoinId() { return besoinId; }

    public boolean repondADemande() { return besoinId != null; }

    public void repondreA(UUID besoinId) { this.besoinId = besoinId; }

    public String photo() { return photo; }

    public void attacherPhoto(String cle) { this.photo = cle; }

    public Contenant contenant() { return contenant; }

    public BigDecimal poidsContenantKg() { return poidsContenantKg; }

    public void conditionner(Contenant contenant, BigDecimal poidsKg) {
        this.contenant = contenant;
        this.poidsContenantKg = poidsKg;
    }

    public boolean reponseRefusee() { return reponseRefusee; }

    public boolean reponseEnAttente() { return besoinId != null && !reponseRefusee && statut == StatutOffre.DISPONIBLE; }

    public void refuserReponse() {
        if (!reponseEnAttente()) {
            throw new IllegalStateException("cette réponse n'attend plus de décision");
        }
        this.reponseRefusee = true;
    }

    @Override public String reference() { return reference; }
    @Override public Filiere filiere() { return filiere; }
    @Override public Kilogrammes quantiteDisponible() { return Kilogrammes.de(quantiteKg); }
    @Override public Qualite qualite() { return qualite; }
    @Override public Fcfa prixDemandeParKg() { return Fcfa.de(prixParKg); }
    @Override public LocalDate disponibleLe() { return disponibleLe; }
    @Override public Lieu lieuEnlevement() { return new Lieu(lieuNom, lieuLatitude, lieuLongitude); }
    @Override public int indiceFiabilite() { return indiceFiabilite; }
}
