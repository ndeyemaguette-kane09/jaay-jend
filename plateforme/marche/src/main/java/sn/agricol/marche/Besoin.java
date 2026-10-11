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
import sn.agricol.marche.domaine.CritereBesoin;
import sn.agricol.marche.domaine.Lieu;
import sn.agricol.shared.Contenant;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;

@Entity
@Table(name = "besoin")
public class Besoin implements CritereBesoin {

    @Id
    private UUID id;

    @Column(name = "acheteur_id", nullable = false)
    private UUID acheteurId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Filiere filiere;

    @Column(name = "quantite_kg", nullable = false)
    private BigDecimal quantiteKg;

    @Enumerated(EnumType.STRING)
    @Column(name = "qualite_minimale", nullable = false)
    private Qualite qualiteMinimale;

    @Column(name = "prix_cible_par_kg", nullable = false)
    private BigDecimal prixCibleParKg;

    @Column(name = "debut_fenetre", nullable = false)
    private LocalDate debutFenetre;

    @Column(name = "fin_fenetre", nullable = false)
    private LocalDate finFenetre;

    @Column(name = "lieu_nom", nullable = false)
    private String lieuNom;

    @Column(name = "lieu_latitude", nullable = false)
    private double lieuLatitude;

    @Column(name = "lieu_longitude", nullable = false)
    private double lieuLongitude;

    @Column(name = "rayon_maximal_km", nullable = false)
    private int rayonMaximalKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutBesoin statut;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    @Enumerated(EnumType.STRING)
    @Column(name = "contenant")
    private Contenant contenant;

    @Column(name = "poids_contenant_kg")
    private BigDecimal poidsContenantKg;

    @Column(name = "code")
    private String code;

    protected Besoin() {}

    public Besoin(UUID acheteurId, Filiere filiere, Kilogrammes quantite, Qualite qualiteMinimale,
                  Fcfa prixCibleParKg, LocalDate debutFenetre, LocalDate finFenetre,
                  Lieu lieuLivraison, int rayonMaximalKm) {
        if (finFenetre.isBefore(debutFenetre)) {
            throw new IllegalArgumentException("fenetre de livraison inversee");
        }
        this.id = UUID.randomUUID();
        this.acheteurId = acheteurId;
        this.filiere = filiere;
        this.quantiteKg = quantite.valeur();
        this.qualiteMinimale = qualiteMinimale;
        this.prixCibleParKg = prixCibleParKg.valeur();
        this.debutFenetre = debutFenetre;
        this.finFenetre = finFenetre;
        this.lieuNom = lieuLivraison.nom();
        this.lieuLatitude = lieuLivraison.latitude();
        this.lieuLongitude = lieuLivraison.longitude();
        this.rayonMaximalKm = rayonMaximalKm;
        this.statut = StatutBesoin.OUVERT;
        this.creeLe = Instant.now();
    }

    public UUID id() { return id; }
    public UUID acheteurId() { return acheteurId; }
    public StatutBesoin statut() { return statut; }
    public Instant creeLe() { return creeLe; }

    public void cloturer() { this.statut = StatutBesoin.CLOTURE; }

    public String code() { return code; }

    public void attribuerCode(String code) {
        if (this.code != null) {
            throw new IllegalStateException("cette demande a déjà un code : " + this.code);
        }
        this.code = code;
    }

    public Contenant contenant() { return contenant; }

    public BigDecimal poidsContenantKg() { return poidsContenantKg; }

    public void conditionner(Contenant contenant, BigDecimal poidsKg) {
        this.contenant = contenant;
        this.poidsContenantKg = poidsKg;
    }

    @Override public Filiere filiere() { return filiere; }
    @Override public Kilogrammes quantite() { return Kilogrammes.de(quantiteKg); }
    @Override public Qualite qualiteMinimale() { return qualiteMinimale; }
    @Override public Fcfa prixCibleParKg() { return Fcfa.de(prixCibleParKg); }
    @Override public LocalDate debutFenetre() { return debutFenetre; }
    @Override public LocalDate finFenetre() { return finFenetre; }
    @Override public Lieu lieuLivraison() { return new Lieu(lieuNom, lieuLatitude, lieuLongitude); }
    @Override public int rayonMaximalKm() { return rayonMaximalKm; }
}
