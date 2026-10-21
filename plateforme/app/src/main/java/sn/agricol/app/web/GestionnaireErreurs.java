package sn.agricol.app.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import sn.agricol.app.securite.AccesRefuseException;

@ControllerAdvice(assignableTypes = {ControleurBesoins.class, ControleurTableauDeBord.class,
        ControleurCommandes.class, ControleurActeurs.class, ControleurLivraisons.class, ControleurRelais.class,
        ControleurAgriculteur.class, ControleurProfil.class, ControleurNotifications.class,
        ControleurInscriptionsAdmin.class, ControleurBonLivraison.class})
public class GestionnaireErreurs {

    private static final Logger JOURNAL = LoggerFactory.getLogger(GestionnaireErreurs.class);

    private final boolean profilLocal;

    public GestionnaireErreurs(Environment environnement) {
        this.profilLocal = environnement.matchesProfiles("local");
    }

    @ExceptionHandler(AccesRefuseException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accesRefuse(AccesRefuseException refus, Model modele) {
        JOURNAL.warn("accès refusé : {}", refus.getMessage());
        modele.addAttribute("titreErreur", "Accès refusé");
        modele.addAttribute("messageErreur", refus.getMessage());
        return "erreur";
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String actionImpossible(RuntimeException refus, Model modele) {
        JOURNAL.warn("action impossible : {}", refus.getMessage());
        modele.addAttribute("titreErreur", "Action impossible");
        modele.addAttribute("messageErreur", refus.getMessage());
        return "erreur";
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String afficher(Exception echec, Model modele) {
        JOURNAL.error("échec de traitement de la requête", echec);
        modele.addAttribute("titreErreur", "Quelque chose n'a pas fonctionné");
        if (profilLocal) {
            modele.addAttribute("typeErreur", echec.getClass().getSimpleName());
            modele.addAttribute("messageErreur",
                    echec.getMessage() == null ? "aucun détail disponible" : echec.getMessage());
        } else {
            modele.addAttribute("messageErreur", "Réessaie dans un instant. Si ça continue, préviens l'équipe.");
        }
        return "erreur";
    }
}
