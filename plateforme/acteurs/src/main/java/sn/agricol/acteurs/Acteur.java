package sn.agricol.acteurs;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sn.agricol.shared.NumeroTelephone;

@Entity
@Table(name = "acteur")
public class Acteur {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nom;

    @Column(name = "telephone", nullable = false, unique = true)
    private String telephone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "zone")
    private String zone;

    @Column(name = "verifie", nullable = false)
    private boolean verifie;

    @Column(name = "mot_de_passe")
    private String motDePasse;

    @Column(name = "indice_fiabilite", nullable = false)
    private int indiceFiabilite;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    @Enumerated(EnumType.STRING)
    @Column(name = "canal_contact", nullable = false)
    private CanalContact canalContact = CanalContact.SMS;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_compte", nullable = false)
    private StatutCompte statutCompte = StatutCompte.ACTIF;

    @Column(name = "photo")
    private String photo;

    protected Acteur() {}

    public Acteur(String nom, NumeroTelephone telephone, Role role, String zone) {
        this.id = UUID.randomUUID();
        this.nom = nom;
        this.telephone = telephone.format();
        this.role = role;
        this.zone = zone;
        this.verifie = false;
        this.indiceFiabilite = 50;
        this.creeLe = Instant.now();
    }

    public UUID id() { return id; }
    public String nom() { return nom; }
    public NumeroTelephone telephone() { return NumeroTelephone.de(telephone); }
    public Role role() { return role; }
    public String zone() { return zone; }
    public boolean verifie() { return verifie; }
    public int indiceFiabilite() { return indiceFiabilite; }
    public Instant creeLe() { return creeLe; }
    public CanalContact canalContact() { return canalContact; }

    public void changerCanal(CanalContact canal) { this.canalContact = canal; }

    public void changerTelephone(NumeroTelephone nouveau) { this.telephone = nouveau.format(); }

    public void renommer(String nom) { this.nom = nom; }

    public void changerZone(String zone) { this.zone = zone; }

    public String photo() { return photo; }

    public void changerPhoto(String cle) { this.photo = cle; }

    public String motDePasse() { return motDePasse; }

    public boolean peutSeConnecter() { return motDePasse != null && !motDePasse.isBlank(); }

    public void definirMotDePasse(String empreinte) {
        if (empreinte == null || empreinte.isBlank()) {
            throw new IllegalArgumentException("empreinte de mot de passe vide");
        }
        this.motDePasse = empreinte;
    }

    public void retirerAccesWeb() { this.motDePasse = null; }

    public void verifier() { this.verifie = true; }

    public StatutCompte statutCompte() { return statutCompte; }

    public boolean estActif() { return statutCompte == StatutCompte.ACTIF; }

    public void mettreEnAttente() { this.statutCompte = StatutCompte.EN_ATTENTE; }

    public void activer() {
        if (statutCompte != StatutCompte.EN_ATTENTE) {
            throw new IllegalStateException("ce compte n'est pas en attente de validation");
        }
        this.statutCompte = StatutCompte.ACTIF;
        this.verifie = true;
    }

    public void refuser() {
        if (statutCompte != StatutCompte.EN_ATTENTE) {
            throw new IllegalStateException("ce compte n'est pas en attente de validation");
        }
        this.statutCompte = StatutCompte.REFUSE;
    }

    public void retablirSansAccesWeb() {
        if (peutSeConnecter()) {
            throw new IllegalStateException("retirer l'accès web avant de rétablir le compte");
        }
        this.statutCompte = StatutCompte.ACTIF;
    }

    public void ajusterFiabilite(int nouvelIndice) {
        this.indiceFiabilite = Math.max(0, Math.min(100, nouvelIndice));
    }
}
