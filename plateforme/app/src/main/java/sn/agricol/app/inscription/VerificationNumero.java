package sn.agricol.app.inscription;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import sn.agricol.acteurs.Role;

/**
 * Preuve qu'une personne détient un numéro : un code envoyé par SMS, valable 10 minutes, 5 essais.
 * Rien n'est créé ni modifié sur un compte avant que le bon code soit saisi.
 */
@Entity
@Table(name = "verification_numero")
public class VerificationNumero {

    public static final Duration VALIDITE = Duration.ofMinutes(10);
    public static final Duration DELAI_RENVOI = Duration.ofSeconds(60);
    public static final int ESSAIS_AUTORISES = 5;

    public enum Motif { INSCRIPTION, MOT_DE_PASSE }

    public enum Resultat { VALIDE, FAUX, EXPIRE, EPUISE }

    @Id
    @Column(length = 20)
    private String telephone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Motif motif;

    @Column(name = "nom")
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Role role;

    @Column(name = "zone")
    private String zone;

    @Column(name = "empreinte_mot_de_passe")
    private String empreinteMotDePasse;

    @Column(name = "empreinte_code", nullable = false)
    private String empreinteCode;

    @Column(nullable = false)
    private int essais;

    @Column(name = "envoye_le", nullable = false)
    private Instant envoyeLe;

    @Column(name = "expire_le", nullable = false)
    private Instant expireLe;

    protected VerificationNumero() {}

    private VerificationNumero(String telephone, Motif motif, String nom, Role role, String zone,
                               String empreinteMotDePasse) {
        this.telephone = telephone;
        this.motif = motif;
        this.nom = nom;
        this.role = role;
        this.zone = zone;
        this.empreinteMotDePasse = empreinteMotDePasse;
    }

    public static VerificationNumero pourInscription(String telephone, String nom, Role role, String zone,
                                                     String empreinteMotDePasse) {
        return new VerificationNumero(telephone, Motif.INSCRIPTION, nom, role, zone, empreinteMotDePasse);
    }

    public static VerificationNumero pourMotDePasse(String telephone) {
        return new VerificationNumero(telephone, Motif.MOT_DE_PASSE, null, null, null, null);
    }

    public void corrigerInscription(String nom, Role role, String zone, String empreinteMotDePasse) {
        this.nom = nom;
        this.role = role;
        this.zone = zone;
        this.empreinteMotDePasse = empreinteMotDePasse;
    }

    public void nouveauCode(String empreinteCode, Instant maintenant) {
        this.empreinteCode = empreinteCode;
        this.essais = 0;
        this.envoyeLe = maintenant;
        this.expireLe = maintenant.plus(VALIDITE);
    }

    public boolean peutRenvoyer(Instant maintenant) {
        return envoyeLe == null || !maintenant.isBefore(envoyeLe.plus(DELAI_RENVOI));
    }

    public Resultat essayer(boolean codeCorrect, Instant maintenant) {
        if (essais >= ESSAIS_AUTORISES) {
            return Resultat.EPUISE;
        }
        if (!maintenant.isBefore(expireLe)) {
            return Resultat.EXPIRE;
        }
        if (codeCorrect) {
            return Resultat.VALIDE;
        }
        essais++;
        return essais >= ESSAIS_AUTORISES ? Resultat.EPUISE : Resultat.FAUX;
    }

    public int essaisRestants() { return Math.max(0, ESSAIS_AUTORISES - essais); }

    public String telephone() { return telephone; }
    public Motif motif() { return motif; }
    public String nom() { return nom; }
    public Role role() { return role; }
    public String zone() { return zone; }
    public String empreinteMotDePasse() { return empreinteMotDePasse; }
    public String empreinteCode() { return empreinteCode; }
    public Instant envoyeLe() { return envoyeLe; }
}
