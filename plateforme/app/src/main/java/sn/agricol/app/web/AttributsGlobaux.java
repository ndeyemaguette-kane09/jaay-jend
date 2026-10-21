package sn.agricol.app.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.env.Environment;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.securite.ActeurAuthentifie;
import sn.agricol.notification.ServiceNotifications;
import sn.agricol.notification.push.ServicePush;

@ControllerAdvice
public class AttributsGlobaux {

    private final boolean modeLocal;
    private final ServiceNotifications serviceNotifications;
    private final ServiceActeurs serviceActeurs;
    private final ServicePush servicePush;

    public AttributsGlobaux(Environment environnement, ServiceNotifications serviceNotifications,
                            ServiceActeurs serviceActeurs, ServicePush servicePush) {
        this.modeLocal = environnement.matchesProfiles("local");
        this.serviceNotifications = serviceNotifications;
        this.serviceActeurs = serviceActeurs;
        this.servicePush = servicePush;
    }

    @ModelAttribute("clePush")
    public String clePush() {
        return servicePush.clePublique();
    }

    @ModelAttribute("nomAffiche")
    public String nomAffiche() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification != null && authentification.getPrincipal() instanceof ActeurAuthentifie acteur) {
            return serviceActeurs.parId(acteur.id()).nom();
        }
        return "";
    }

    @ModelAttribute("inscriptionsEnAttente")
    public long inscriptionsEnAttente() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification != null && authentification.getPrincipal() instanceof ActeurAuthentifie acteur
                && acteur.estAdmin()) {
            return serviceActeurs.nombreInscriptionsEnAttente();
        }
        return 0;
    }

    @ModelAttribute("cheminCourant")
    public String cheminCourant(HttpServletRequest requete) {
        return requete.getRequestURI().substring(requete.getContextPath().length());
    }

    @ModelAttribute("photoProfil")
    public String photoProfil() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification != null && authentification.getPrincipal() instanceof ActeurAuthentifie acteur) {
            String photo = serviceActeurs.parId(acteur.id()).photo();
            return photo == null ? null : "/photos/acteurs/" + acteur.id();
        }
        return null;
    }

    @ModelAttribute("modeLocal")
    public boolean modeLocal() {
        return modeLocal;
    }

    @ModelAttribute("nonLues")
    public long nonLues() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification != null && authentification.getPrincipal() instanceof ActeurAuthentifie acteur) {
            return serviceNotifications.nonLues(acteur.id());
        }
        return 0;
    }
}
