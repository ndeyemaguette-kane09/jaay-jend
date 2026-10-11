package sn.agricol.commande.domaine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;

public class ReglementLivraison {

    public static final Duration DELAI_CONTESTATION = Duration.ofHours(2);

    public Reglement calculer(Kilogrammes poidsCommande, Kilogrammes poidsConforme,
                              Kilogrammes poidsRebute, Fcfa prixParKg) {
        if (poidsCommande.equals(Kilogrammes.ZERO)) {
            throw new IllegalArgumentException("commande sans quantite");
        }
        Kilogrammes livre = poidsConforme.plus(poidsRebute);
        if (livre.valeur().compareTo(poidsCommande.valeur()) > 0) {
            throw new IllegalArgumentException("poids constate superieur au poids commande");
        }

        Kilogrammes manquant = poidsCommande.moins(livre);
        BigDecimal taux = poidsConforme.valeur()
                .divide(poidsCommande.valeur(), 4, RoundingMode.HALF_UP);

        return new Reglement(poidsCommande, poidsConforme, poidsRebute, manquant, prixParKg,
                poidsCommande.valorise(prixParKg), poidsConforme.valorise(prixParKg), taux);
    }

    public Instant finDuDelaiDeContestation(Instant constateLe) {
        return constateLe.plus(DELAI_CONTESTATION);
    }

    public boolean delaiExpire(Instant constateLe, Instant maintenant) {
        return !maintenant.isBefore(finDuDelaiDeContestation(constateLe));
    }
}
