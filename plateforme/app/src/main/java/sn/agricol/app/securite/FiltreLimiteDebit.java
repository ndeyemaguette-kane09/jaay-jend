package sn.agricol.app.securite;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limite par adresse IP, avant Spring Security : la connexion, l'inscription et le mot de passe oublié
 * (chaque demande peut envoyer un SMS payant), et les SMS entrants.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class FiltreLimiteDebit extends OncePerRequestFilter {

    private static final Logger JOURNAL = LoggerFactory.getLogger(FiltreLimiteDebit.class);
    private static final int CLES_SUIVIES = 20_000;

    private final LimiteurDebit connexions;
    private final LimiteurDebit codesSms;
    private final LimiteurDebit smsEntrants;

    public FiltreLimiteDebit(@Value("${agricol.limites.connexions-par-quart-heure:20}") int connexions,
                             @Value("${agricol.limites.codes-sms-par-heure:10}") int codesSms,
                             @Value("${agricol.limites.sms-entrants-par-minute:120}") int smsEntrants) {
        this.connexions = new LimiteurDebit(connexions, Duration.ofMinutes(15), CLES_SUIVIES);
        this.codesSms = new LimiteurDebit(codesSms, Duration.ofHours(1), CLES_SUIVIES);
        this.smsEntrants = new LimiteurDebit(smsEntrants, Duration.ofMinutes(1), CLES_SUIVIES);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain suite)
            throws ServletException, IOException {
        String chemin = requete.getRequestURI().substring(requete.getContextPath().length());
        boolean envoi = "POST".equalsIgnoreCase(requete.getMethod());
        LimiteurDebit limiteur = null;
        String retour = null;
        if (chemin.startsWith("/sms/")) {
            limiteur = smsEntrants;
        } else if (envoi && chemin.equals("/connexion")) {
            limiteur = connexions;
            retour = "/connexion?trop";
        } else if (envoi && (chemin.startsWith("/inscription") || chemin.startsWith("/mot-de-passe"))) {
            limiteur = codesSms;
            retour = chemin.startsWith("/inscription") ? "/inscription?trop" : "/mot-de-passe?trop";
        }
        if (limiteur == null) {
            suite.doFilter(requete, reponse);
            return;
        }
        String adresse = requete.getRemoteAddr();
        Instant maintenant = Instant.now();
        if (limiteur.autoriser(adresse, maintenant)) {
            suite.doFilter(requete, reponse);
            return;
        }
        JOURNAL.warn("trop de demandes sur {} depuis {}", chemin, adresse);
        long secondes = Math.max(1, limiteur.attenteAvantProchaine(adresse, maintenant).toSeconds());
        reponse.setHeader("Retry-After", String.valueOf(secondes));
        if (retour == null) {
            reponse.setStatus(429);
            return;
        }
        reponse.sendRedirect(requete.getContextPath() + retour);
    }
}
