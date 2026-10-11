package sn.agricol.app.securite;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import sn.agricol.shared.NumeroTelephone;

@Component
public class GardeConnexion {

    private static final Logger JOURNAL = LoggerFactory.getLogger(GardeConnexion.class);

    public static final int ECHECS_AUTORISES = 5;
    public static final Duration FENETRE = Duration.ofMinutes(15);
    public static final Duration BLOCAGE = Duration.ofMinutes(15);
    private static final int SUIVIS_MAXIMUM = 10_000;

    private record Suivi(int echecs, Instant premierEchec, Instant bloqueJusqua) {}

    private final Map<String, Suivi> suivis = new ConcurrentHashMap<>();

    public boolean estBloque(String numero, Instant maintenant) {
        Suivi suivi = suivis.get(numero);
        return suivi != null && suivi.bloqueJusqua() != null && maintenant.isBefore(suivi.bloqueJusqua());
    }

    public void echec(String numero, Instant maintenant) {
        if (suivis.size() > SUIVIS_MAXIMUM) {
            oublierLesAnciens(maintenant);
        }
        Suivi suivi = suivis.compute(numero, (cle, precedent) -> {
            if (precedent == null || maintenant.isAfter(precedent.premierEchec().plus(FENETRE))) {
                return new Suivi(1, maintenant, null);
            }
            int echecs = precedent.echecs() + 1;
            return new Suivi(echecs, precedent.premierEchec(),
                    echecs >= ECHECS_AUTORISES ? maintenant.plus(BLOCAGE) : precedent.bloqueJusqua());
        });
        if (suivi.echecs() == ECHECS_AUTORISES) {
            JOURNAL.warn("connexion bloquée {} minutes pour {}****", BLOCAGE.toMinutes(),
                    numero.substring(0, Math.max(0, numero.length() - 4)));
        }
    }

    public void reussite(String numero) {
        suivis.remove(numero);
    }

    @EventListener
    public void surEchec(AuthenticationFailureBadCredentialsEvent evenement) {
        normaliser(evenement.getAuthentication().getName()).ifPresent(numero -> echec(numero, Instant.now()));
    }

    @EventListener
    public void surReussite(AuthenticationSuccessEvent evenement) {
        normaliser(evenement.getAuthentication().getName()).ifPresent(this::reussite);
    }

    private void oublierLesAnciens(Instant maintenant) {
        suivis.entrySet().removeIf(entree -> maintenant.isAfter(entree.getValue().premierEchec().plus(FENETRE))
                && (entree.getValue().bloqueJusqua() == null || maintenant.isAfter(entree.getValue().bloqueJusqua())));
    }

    private static java.util.Optional<String> normaliser(String saisie) {
        try {
            return java.util.Optional.of(NumeroTelephone.de(saisie).format());
        } catch (IllegalArgumentException e) {
            return java.util.Optional.empty();
        }
    }
}
