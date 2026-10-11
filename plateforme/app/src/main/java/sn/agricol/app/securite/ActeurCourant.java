package sn.agricol.app.securite;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class ActeurCourant {

    public ActeurAuthentifie exiger() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification == null || !(authentification.getPrincipal() instanceof ActeurAuthentifie acteur)) {
            throw new IllegalStateException("aucun acteur connecté");
        }
        return acteur;
    }
}
