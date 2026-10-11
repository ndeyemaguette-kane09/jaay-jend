package sn.agricol.app.inscription;

import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.notification.domaine.PasserelleSms;

@Service
public class ServiceInscriptions {

    public static final int LONGUEUR_MINIMALE_MOT_DE_PASSE = 8;

    private final ServiceActeurs serviceActeurs;
    private final PasserelleSms passerelle;
    private final PasswordEncoder encodeur;

    public ServiceInscriptions(ServiceActeurs serviceActeurs, PasserelleSms passerelle,
                               PasswordEncoder encodeur) {
        this.serviceActeurs = serviceActeurs;
        this.passerelle = passerelle;
        this.encodeur = encodeur;
    }

    @Transactional
    public Acteur inscrire(String nom, String telephone, Role role, LieuConnu zone, String motDePasse,
                           String confirmation) {
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MINIMALE_MOT_DE_PASSE) {
            throw new IllegalArgumentException("le mot de passe doit faire au moins "
                    + LONGUEUR_MINIMALE_MOT_DE_PASSE + " caractères");
        }
        if (!motDePasse.equals(confirmation)) {
            throw new IllegalArgumentException("les deux mots de passe ne sont pas identiques");
        }
        return serviceActeurs.inscrire(nom, telephone, role, zone.libelle(), encodeur.encode(motDePasse));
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
}
