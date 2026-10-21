package sn.agricol.app.peremption;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import sn.agricol.app.transaction.ServiceTransaction;
import sn.agricol.app.web.Affichage;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.domaine.Peremption;

@Component
public class SurveillancePeremption {

    private static final Logger JOURNAL = LoggerFactory.getLogger(SurveillancePeremption.class);
    private static final ZoneId DAKAR = ZoneId.of("Africa/Dakar");
    private static final DateTimeFormatter JOUR_MOIS = DateTimeFormatter.ofPattern("dd/MM");

    private final ServiceMarche serviceMarche;
    private final ServiceTransaction serviceTransaction;
    private final TransactionTemplate transaction;

    public SurveillancePeremption(ServiceMarche serviceMarche, ServiceTransaction serviceTransaction,
                                  PlatformTransactionManager gestionnaireTransactions) {
        this.serviceMarche = serviceMarche;
        this.serviceTransaction = serviceTransaction;
        this.transaction = new TransactionTemplate(gestionnaireTransactions);
    }

    @Scheduled(fixedDelayString = "${agricol.peremption.intervalle-ms:3600000}", initialDelay = 60_000)
    public void surveiller() {
        int alertees = 0;
        int retirees = 0;
        for (Offre offre : serviceMarche.offresDisponibles()) {
            try {
                Resultat resultat = transaction.execute(etat -> examiner(offre.id(), LocalDate.now(DAKAR)));
                if (resultat == Resultat.ALERTEE) alertees++;
                if (resultat == Resultat.RETIREE) retirees++;
            } catch (RuntimeException e) {
                JOURNAL.warn("péremption de l'offre {} non traitée : {}", offre.reference(), e.getMessage());
            }
        }
        if (alertees + retirees > 0) {
            JOURNAL.info("péremption : {} alerte(s), {} offre(s) retirée(s)", alertees, retirees);
        }
    }

    enum Resultat { RIEN, ALERTEE, RETIREE }

    Resultat examiner(UUID offreId, LocalDate aujourdHui) {
        Offre offre = serviceMarche.offre(offreId);
        Peremption.Etat etat = offre.peremption(aujourdHui);
        String quoi = "ta récolte de " + offre.filiere().libelle() + " (" + Affichage.quantite(offre) + ")";
        if (etat == Peremption.Etat.PERIME) {
            serviceMarche.perimer(offre.id());
            serviceTransaction.informerProducteur(offre.producteurId(), "Offre retirée : " + quoi
                    + " a dépassé sa durée de conservation. Si elle est encore bonne, déclare-la à nouveau.");
            return Resultat.RETIREE;
        }
        if (etat == Peremption.Etat.A_ECOULER && !offre.alertePeremptionEnvoyee()) {
            List<Besoin> demandes = serviceMarche.besoinsOuverts().stream()
                    .filter(b -> b.filiere() == offre.filiere())
                    .toList();
            String suite = demandes.isEmpty()
                    ? " Baisse ton prix pour vendre plus vite."
                    : " " + demandes.size() + (demandes.size() > 1 ? " demandes ouvertes" : " demande ouverte")
                            + " : envoie DEMANDES " + offre.filiere().name().split("_")[0] + ".";
            serviceTransaction.informerProducteur(offre.producteurId(), "À vendre vite : " + quoi
                    + " se garde jusqu'au " + JOUR_MOIS.format(offre.aVendreAvant()) + "." + suite);
            serviceMarche.noterAlertePeremption(offre.id(), Instant.now());
            return Resultat.ALERTEE;
        }
        return Resultat.RIEN;
    }
}
