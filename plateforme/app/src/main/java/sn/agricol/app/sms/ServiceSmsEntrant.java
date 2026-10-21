package sn.agricol.app.sms;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.prix.ServicePrix;
import sn.agricol.app.transaction.ServiceTransaction;
import sn.agricol.app.web.Affichage;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.marche.domaine.ReleveDesPrix;
import sn.agricol.notification.domaine.AnalyseurSmsEntrant;
import sn.agricol.notification.domaine.CommandeSms;
import sn.agricol.notification.domaine.PasserelleSms;
import sn.agricol.notification.domaine.RedacteurMessages;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.NumeroTelephone;
import sn.agricol.shared.Qualite;
import sn.agricol.shared.UniteTerrain;

@Service
public class ServiceSmsEntrant {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ServiceSmsEntrant.class);
    private static final DateTimeFormatter JOUR_MOIS = DateTimeFormatter.ofPattern("dd/MM");

    private final AnalyseurSmsEntrant analyseur;
    private final RedacteurMessages redacteur;
    private final PasserelleSms passerelle;
    private final ServiceActeurs serviceActeurs;
    private final ServiceMarche serviceMarche;
    private final ServiceTransaction serviceTransaction;
    private final TransactionTemplate transaction;
    private final ServicePrix servicePrix;

    public ServiceSmsEntrant(AnalyseurSmsEntrant analyseur, RedacteurMessages redacteur,
                             PasserelleSms passerelle, ServiceActeurs serviceActeurs,
                             ServiceMarche serviceMarche, ServiceTransaction serviceTransaction,
                             PlatformTransactionManager gestionnaireTransactions, ServicePrix servicePrix) {
        this.analyseur = analyseur;
        this.redacteur = redacteur;
        this.passerelle = passerelle;
        this.serviceActeurs = serviceActeurs;
        this.serviceMarche = serviceMarche;
        this.serviceTransaction = serviceTransaction;
        this.transaction = new TransactionTemplate(gestionnaireTransactions);
        this.servicePrix = servicePrix;
    }

    /**
     * Tout SMS reçu d'un numéro valide obtient une réponse. Si l'action échoue, elle est annulée seule
     * et l'explication part quand même, dans sa propre transaction.
     */
    public String traiter(String expediteur, String texte) {
        NumeroTelephone numero = NumeroTelephone.de(expediteur);
        Optional<Acteur> acteur = serviceActeurs.chercherParTelephone(numero);
        if (acteur.isEmpty()) {
            return repondre(numero, List.of(redacteur.numeroInconnu()));
        }
        CommandeSms commande = analyseur.analyser(texte);
        List<String> reponses;
        try {
            reponses = transaction.execute(etat -> {
                List<String> calculees = repondreA(acteur.get(), commande);
                calculees.forEach(reponse -> passerelle.envoyer(numero, reponse));
                return calculees;
            });
        } catch (RuntimeException e) {
            JOURNAL.info("SMS de {}**** refusé : {}", numero.format().substring(0, numero.format().length() - 4),
                    e.getMessage());
            return repondre(numero, List.of(redacteur.refus(e.getMessage())));
        }
        return String.join("\n", reponses);
    }

    private String repondre(NumeroTelephone numero, List<String> reponses) {
        transaction.executeWithoutResult(etat -> reponses.forEach(reponse -> passerelle.envoyer(numero, reponse)));
        return String.join("\n", reponses);
    }

    private List<String> repondreA(Acteur acteur, CommandeSms commande) {
        if (commande instanceof CommandeSms.ConsulterDemandes consultation) {
            exigerProducteur(acteur);
            return demandesPour(acteur, consultation);
        }
        if (commande instanceof CommandeSms.VendreSurDemande vente) {
            exigerProducteur(acteur);
            return List.of(vendre(acteur, vente));
        }
        return List.of(repondreParUnSms(acteur, commande));
    }

    private String repondreParUnSms(Acteur acteur, CommandeSms commande) {
        if (commande instanceof CommandeSms.DeclarerOffre offre) {
            exigerProducteur(acteur);
            return enregistrerOffre(acteur, offre);
        }
        if (commande instanceof CommandeSms.DemanderAide) {
            return redacteur.aide();
        }
        if (commande instanceof CommandeSms.NonComprise nonComprise) {
            return redacteur.incomprehension(nonComprise.explication());
        }
        if (commande instanceof CommandeSms.PublierBesoin) {
            return "Publication de besoin par SMS non encore ouverte.";
        }
        if (commande instanceof CommandeSms.Repondre reponse) {
            exigerProducteur(acteur);
            return serviceTransaction.repondreParSms(reponse.codeProposition(), reponse.accepte(), acteur.id());
        }
        if (commande instanceof CommandeSms.ConsulterPrix consultation) {
            return prix(consultation.filiere());
        }
        return redacteur.aide();
    }

    private String prix(Filiere filiere) {
        if (filiere == null) {
            List<RedacteurMessages.PrixResume> releve = servicePrix.duJour().stream().map(ServiceSmsEntrant::resume)
                    .toList();
            return releve.isEmpty() ? redacteur.aucunPrix(null) : redacteur.resumePrix(releve);
        }
        return servicePrix.duJour(filiere).map(p -> redacteur.prix(resume(p)))
                .orElseGet(() -> redacteur.aucunPrix(filiere.libelle()));
    }

    private static RedacteurMessages.PrixResume resume(ReleveDesPrix.PrixProduit prix) {
        return new RedacteurMessages.PrixResume(prix.filiere().libelle(),
                prix.aDesVentes() ? Affichage.fcfa(prix.prixPaye()) : null,
                prix.aDesVentes() ? Affichage.kg(Kilogrammes.de(prix.kilosVendus())) : null,
                prix.aDesOffres() ? Affichage.fcfa(prix.prixDemandeMinimum()) : null,
                prix.aDesOffres() ? Affichage.fcfa(prix.prixDemandeMaximum()) : null,
                prix.nombreOffres());
    }

    private List<String> demandesPour(Acteur producteur, CommandeSms.ConsulterDemandes consultation) {
        Optional<LieuConnu> zone = LieuConnu.chercher(producteur.zone());
        Comparator<Besoin> plusProchesDAbord = Comparator.comparingDouble(
                b -> zone.map(z -> z.lieu().distanceKm(b.lieuLivraison())).orElse(0.0));
        List<RedacteurMessages.DemandeResumee> demandes = serviceMarche.besoinsOuverts().stream()
                .filter(b -> b.code() != null)
                .filter(b -> consultation.filiere() == null || b.filiere() == consultation.filiere())
                .sorted(plusProchesDAbord)
                .map(b -> new RedacteurMessages.DemandeResumee(b.code(), b.filiere().libelle(),
                        b.quantite().toString(), b.prixCibleParKg().toString(), b.lieuLivraison().nom(),
                        b.finFenetre().format(JOUR_MOIS)))
                .toList();
        return redacteur.demandes(demandes,
                consultation.filiere() == null ? null : consultation.filiere().libelle(), consultation.page());
    }

    private String vendre(Acteur producteur, CommandeSms.VendreSurDemande vente) {
        Offre offre = serviceTransaction.vendreSurDemandeParSms(producteur.id(), vente.codeDemande(),
                vente.quantite(), vente.prixParKg());
        return redacteur.reponseADemande(vente.codeDemande(), offre.filiere(), offre.quantiteDisponible(),
                offre.prixDemandeParKg());
    }

    private void exigerProducteur(Acteur acteur) {
        if (acteur.role() != Role.PRODUCTEUR) {
            throw new IllegalStateException("ce service SMS est reserve aux agriculteurs");
        }
    }

    private String enregistrerOffre(Acteur acteur, CommandeSms.DeclarerOffre commande) {
        Optional<LieuConnu> zone = LieuConnu.chercher(acteur.zone());
        if (zone.isEmpty()) {
            return "Ta zone n'est pas reconnue. Contacte le service pour la corriger.";
        }
        Offre offre = serviceMarche.declarerOffre(acteur.id(), commande.filiere(), commande.quantite(),
                Qualite.C, Fcfa.de(commande.prixParKg()), LocalDate.now(), zone.get().lieu(),
                acteur.indiceFiabilite(), "SMS");
        return redacteur.confirmationOffre(offre.filiere(), offre.quantiteDisponible(),
                commande.uniteSaisie() == null ? UniteTerrain.KG : commande.uniteSaisie());
    }
}
