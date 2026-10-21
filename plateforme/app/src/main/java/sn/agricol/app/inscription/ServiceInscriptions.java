package sn.agricol.app.inscription;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.inscription.VerificationNumero.Motif;
import sn.agricol.app.inscription.VerificationNumero.Resultat;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.notification.domaine.PasserelleSms;
import sn.agricol.shared.NumeroTelephone;

@Service
public class ServiceInscriptions {

    public static final int LONGUEUR_MINIMALE_MOT_DE_PASSE = 8;

    public record Confirmation(Resultat resultat, int essaisRestants) {
        public boolean valide() { return resultat == Resultat.VALIDE; }
        public boolean termine() { return resultat == Resultat.EXPIRE || resultat == Resultat.EPUISE; }
    }

    private final ServiceActeurs serviceActeurs;
    private final PasserelleSms passerelle;
    private final PasswordEncoder encodeur;
    private final DepotVerifications verifications;
    private final Clock horloge;
    private final SecureRandom hasard = new SecureRandom();

    public ServiceInscriptions(ServiceActeurs serviceActeurs, PasserelleSms passerelle,
                               PasswordEncoder encodeur, DepotVerifications verifications) {
        this.serviceActeurs = serviceActeurs;
        this.passerelle = passerelle;
        this.encodeur = encodeur;
        this.verifications = verifications;
        this.horloge = Clock.systemUTC();
    }

    /**
     * Un numéro déjà inscrit ne peut pas être repris, sauf un agriculteur SMS sans accès web
     * qui ouvre son accès web : le code reçu sur son téléphone prouve que c'est bien lui.
     */
    @Transactional
    public NumeroTelephone demanderInscription(String nom, String telephone, Role role, LieuConnu zone,
                                               String motDePasse, String confirmation) {
        if (role == null || !role.inscriptionLibre()) {
            throw new IllegalArgumentException("ce métier ne s'ouvre pas par inscription");
        }
        if (nom == null || nom.isBlank() || nom.strip().length() > 120) {
            throw new IllegalArgumentException("le nom est obligatoire (120 caractères au plus)");
        }
        if (zone == null) {
            throw new IllegalArgumentException("choisis ta zone");
        }
        exigerMotDePasse(motDePasse, confirmation);
        NumeroTelephone numero = NumeroTelephone.de(telephone);
        Optional<Acteur> existant = serviceActeurs.chercherParTelephone(numero);
        boolean producteurSmsQuiPasseAuWeb = existant.isPresent() && existant.get().role() == Role.PRODUCTEUR
                && role == Role.PRODUCTEUR && !existant.get().peutSeConnecter();
        if (existant.isPresent() && !producteurSmsQuiPasseAuWeb) {
            throw new IllegalStateException("numero deja enregistre : " + numero.format());
        }

        Instant maintenant = horloge.instant();
        VerificationNumero precedente = verifications.findById(numero.format()).orElse(null);
        String empreinte = encodeur.encode(motDePasse);
        if (precedente != null && precedente.motif() == Motif.INSCRIPTION && !precedente.peutRenvoyer(maintenant)) {
            precedente.corrigerInscription(nom.strip(), role, zone.libelle(), empreinte);
            verifications.save(precedente);
            return numero;
        }
        envoyerCode(VerificationNumero.pourInscription(numero.format(), nom.strip(), role, zone.libelle(), empreinte),
                numero, maintenant);
        return numero;
    }

    @Transactional
    public Confirmation confirmerInscription(NumeroTelephone numero, String code) {
        VerificationNumero verification = enCours(numero, Motif.INSCRIPTION);
        Confirmation confirmation = essayer(verification, code);
        if (confirmation.valide()) {
            serviceActeurs.inscrire(verification.nom(), numero.format(), verification.role(), verification.zone(),
                    verification.empreinteMotDePasse());
            verifications.delete(verification);
        }
        return confirmation;
    }

    /**
     * La réponse est la même que le numéro ait un compte ou non, pour ne pas révéler qui est inscrit.
     */
    @Transactional
    public NumeroTelephone demanderNouveauMotDePasse(String telephone) {
        NumeroTelephone numero = NumeroTelephone.de(telephone);
        Optional<Acteur> acteur = serviceActeurs.chercherParTelephone(numero);
        if (acteur.isEmpty() || !acteur.get().peutSeConnecter() || !acteur.get().estActif()) {
            return numero;
        }
        Instant maintenant = horloge.instant();
        VerificationNumero precedente = verifications.findById(numero.format()).orElse(null);
        if (precedente != null && precedente.motif() == Motif.MOT_DE_PASSE && !precedente.peutRenvoyer(maintenant)) {
            return numero;
        }
        envoyerCode(VerificationNumero.pourMotDePasse(numero.format()), numero, maintenant);
        return numero;
    }

    @Transactional
    public Confirmation changerMotDePasse(NumeroTelephone numero, String code, String motDePasse,
                                          String confirmation) {
        exigerMotDePasse(motDePasse, confirmation);
        VerificationNumero verification = enCours(numero, Motif.MOT_DE_PASSE);
        Confirmation resultat = essayer(verification, code);
        if (resultat.valide()) {
            Acteur acteur = serviceActeurs.parTelephone(numero.format());
            serviceActeurs.ouvrirAccesWeb(acteur.id(), encodeur.encode(motDePasse));
            verifications.delete(verification);
            passerelle.envoyer(numero, "Jaay-Jend : ton mot de passe vient d'etre change. Si ce n'est pas toi, "
                    + "previens l'equipe tout de suite.");
        }
        return resultat;
    }

    @Transactional
    public boolean renvoyerCode(NumeroTelephone numero) {
        VerificationNumero verification = verifications.findById(numero.format()).orElse(null);
        Instant maintenant = horloge.instant();
        if (verification == null || !verification.peutRenvoyer(maintenant)) {
            return false;
        }
        envoyerCode(verification, numero, maintenant);
        return true;
    }

    @Transactional
    public Acteur valider(UUID acteurId) {
        Acteur acteur = serviceActeurs.validerInscription(acteurId);
        passerelle.envoyer(acteur.telephone(), "Jaay-Jënd : ton compte est activé. "
                + "Connecte-toi avec ton numéro et ton mot de passe.");
        return acteur;
    }

    @Transactional
    public Acteur refuser(UUID acteurId) {
        Acteur acteur = serviceActeurs.refuserInscription(acteurId);
        passerelle.envoyer(acteur.telephone(), acteur.role() == Role.PRODUCTEUR
                ? "Jaay-Jënd : ton accès web n'a pas été ouvert. Tu peux toujours vendre par SMS, "
                        + "envoie AIDE pour les commandes."
                : "Jaay-Jënd : ton inscription n'a pas été retenue. Contacte l'équipe pour en savoir plus.");
        return acteur;
    }

    /**
     * Les deux numéros sont prévenus : si le changement n'est pas voulu, l'ancien titulaire le sait tout de suite.
     */
    @Transactional
    public Acteur changerTelephoneParAdmin(UUID acteurId, String nouveauSaisi) {
        NumeroTelephone nouveau = NumeroTelephone.de(nouveauSaisi);
        NumeroTelephone ancien = serviceActeurs.parId(acteurId).telephone();
        Acteur acteur = serviceActeurs.changerTelephone(acteurId, nouveau);
        verifications.findById(ancien.format()).ifPresent(verifications::delete);
        passerelle.envoyer(ancien, "Jaay-Jend : ton compte est maintenant lie au numero " + nouveau.format()
                + ". Si ce n'est pas toi qui l'as demande, previens l'equipe.");
        passerelle.envoyer(nouveau, "Jaay-Jend : ce numero est maintenant celui de ton compte. Connecte-toi avec "
                + "lui et ton mot de passe habituel.");
        return acteur;
    }

    private void envoyerCode(VerificationNumero verification, NumeroTelephone numero, Instant maintenant) {
        String code = String.format("%06d", hasard.nextInt(1_000_000));
        verification.nouveauCode(encodeur.encode(code), maintenant);
        verifications.save(verification);
        passerelle.envoyer(numero, "Jaay-Jend : ton code est " + code + ". Il expire dans "
                + VerificationNumero.VALIDITE.toMinutes() + " minutes. Ne le donne a personne, meme a l'equipe.");
    }

    private VerificationNumero enCours(NumeroTelephone numero, Motif motif) {
        return verifications.findById(numero.format())
                .filter(v -> v.motif() == motif)
                .orElseThrow(() -> new IllegalStateException("aucun code en cours pour ce numéro, recommence"));
    }

    private Confirmation essayer(VerificationNumero verification, String code) {
        String saisi = code == null ? "" : code.replaceAll("\\s", "");
        boolean correct = saisi.matches("[0-9]{6}") && encodeur.matches(saisi, verification.empreinteCode());
        Resultat resultat = verification.essayer(correct, horloge.instant());
        if (resultat == Resultat.EXPIRE || resultat == Resultat.EPUISE) {
            verifications.delete(verification);
        } else if (resultat == Resultat.FAUX) {
            verifications.save(verification);
        }
        return new Confirmation(resultat, verification.essaisRestants());
    }

    private static void exigerMotDePasse(String motDePasse, String confirmation) {
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MINIMALE_MOT_DE_PASSE) {
            throw new IllegalArgumentException("le mot de passe doit faire au moins "
                    + LONGUEUR_MINIMALE_MOT_DE_PASSE + " caractères");
        }
        if (!motDePasse.equals(confirmation)) {
            throw new IllegalArgumentException("les deux mots de passe ne sont pas identiques");
        }
    }
}
