package sn.agricol.app.securite;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Au plus {@code maximum} demandes par clé sur une fenêtre glissante. La mémoire est bornée :
 * au-delà de {@code clesSuivies} clés, les fenêtres vides sont oubliées.
 */
public class LimiteurDebit {

    private final int maximum;
    private final Duration fenetre;
    private final int clesSuivies;
    private final Map<String, Deque<Instant>> demandes = new ConcurrentHashMap<>();

    public LimiteurDebit(int maximum, Duration fenetre, int clesSuivies) {
        this.maximum = maximum;
        this.fenetre = fenetre;
        this.clesSuivies = clesSuivies;
    }

    public boolean autoriser(String cle, Instant maintenant) {
        if (demandes.size() > clesSuivies) {
            oublierLesFenetresVides(maintenant);
        }
        Deque<Instant> historique = demandes.computeIfAbsent(cle, c -> new ArrayDeque<>());
        synchronized (historique) {
            purger(historique, maintenant);
            if (historique.size() >= maximum) {
                return false;
            }
            historique.addLast(maintenant);
            return true;
        }
    }

    public Duration attenteAvantProchaine(String cle, Instant maintenant) {
        Deque<Instant> historique = demandes.get(cle);
        if (historique == null) {
            return Duration.ZERO;
        }
        synchronized (historique) {
            purger(historique, maintenant);
            if (historique.size() < maximum) {
                return Duration.ZERO;
            }
            return Duration.between(maintenant, historique.peekFirst().plus(fenetre));
        }
    }

    private void purger(Deque<Instant> historique, Instant maintenant) {
        Instant limite = maintenant.minus(fenetre);
        while (!historique.isEmpty() && !historique.peekFirst().isAfter(limite)) {
            historique.pollFirst();
        }
    }

    private void oublierLesFenetresVides(Instant maintenant) {
        demandes.entrySet().removeIf(entree -> {
            synchronized (entree.getValue()) {
                purger(entree.getValue(), maintenant);
                return entree.getValue().isEmpty();
            }
        });
    }
}
