package sn.agricol.app.transaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.CanalContact;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.web.Affichage;
import sn.agricol.commande.Commande;
import sn.agricol.commande.Proposition;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.domaine.CalculFiabilite;
import sn.agricol.commande.domaine.PiecesLivraison;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.StatutBesoin;
import sn.agricol.marche.StatutOffre;
import sn.agricol.notification.ServiceAppels;
import sn.agricol.notification.ServiceNotifications;
import sn.agricol.notification.TacheAppel;
import sn.agricol.notification.domaine.PasserelleSms;
import sn.agricol.notification.domaine.RedacteurMessages;
import sn.agricol.shared.Contenant;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;
import sn.agricol.shared.UniteTerrain;

@Service
public class ServiceTransaction {

    private final ServiceCommande serviceCommande;
    private final ServiceMarche serviceMarche;
    private final ServiceActeurs serviceActeurs;
    private final CalculFiabilite calculFiabilite;
    private final RedacteurMessages redacteur;
    private final PasserelleSms passerelle;
    private final ServiceNotifications notifications;
    private final ServiceAppels appels;

    public ServiceTransaction(ServiceCommande serviceCommande, ServiceMarche serviceMarche,
                              ServiceActeurs serviceActeurs, CalculFiabilite calculFiabilite,
                              RedacteurMessages redacteur, PasserelleSms passerelle,
                              ServiceNotifications notifications, ServiceAppels appels) {
        this.serviceCommande = serviceCommande;
        this.serviceMarche = serviceMarche;
        this.serviceActeurs = serviceActeurs;
        this.calculFiabilite = calculFiabilite;
        this.redacteur = redacteur;
        this.passerelle = passerelle;
        this.notifications = notifications;
        this.appels = appels;
    }

    @Transactional
    public Proposition proposer(UUID besoinId, String referenceOffre) {
        Besoin besoin = serviceMarche.besoin(besoinId);
        Offre offre = serviceMarche.offreParReference(referenceOffre);

        Kilogrammes quantite = offre.quantiteDisponible().couvre(besoin.quantite())
                ? besoin.quantite()
                : offre.quantiteDisponible();

        serviceMarche.reserver(offre.id());
        Proposition proposition = serviceCommande.proposer(besoinId, offre.id(), besoin.acheteurId(),
                offre.producteurId(), quantite, offre.prixDemandeParKg());

        Acteur producteur = serviceActeurs.parId(offre.producteurId());
        if (producteur.canalContact() == CanalContact.APPEL) {
            appels.creer(producteur.id(), "Proposition " + proposition.code() + " : un acheteur veut "
                    + quantite + " de " + offre.filiere().libelle() + " à " + offre.prixDemandeParKg()
                    + " par kg, soit " + proposition.montant() + " au total, livraison à "
                    + besoin.lieuLivraison().nom() + ".", proposition.code());
        } else {
            passerelle.envoyer(producteur.telephone(), redacteur.propositionAuProducteur(
                    proposition.code(), offre.filiere(), quantite, UniteTerrain.KG,
                    proposition.montant(), besoin.lieuLivraison().nom()));
        }
        if (producteur.peutSeConnecter()) {
            notifications.creer(producteur.id(), serviceActeurs.parId(besoin.acheteurId()).nom() + " te propose d'acheter "
                    + Affichage.quantiteDe(quantite, offre.filiere().libelle()) + " pour "
                    + Affichage.fcfa(proposition.montant()) + ".", "/agriculteur");
        }

        return proposition;
    }

    @Transactional
    public String repondreParSms(String code, boolean accepte, UUID producteurId) {
        if (accepte) {
            Commande commande = serviceCommande.accepter(code, producteurId);
            notifications.creer(commande.acheteurId(),
                    serviceActeurs.parId(producteurId).nom() + " a accepté ta proposition " + code
                            + " : commande " + commande.reference() + " confirmée.",
                    "/commandes/" + commande.id());
            return "Commande " + commande.reference() + " confirmée pour "
                    + commande.montantInitial() + ". Tu seras prévenu pour le transport.";
        }
        Proposition refusee = serviceCommande.refuser(code, producteurId);
        serviceMarche.liberer(refusee.offreId());
        notifications.creer(refusee.acheteurId(),
                serviceActeurs.parId(producteurId).nom() + " a refusé ta proposition " + code
                        + ". Choisis une autre offre.",
                "/besoins/" + refusee.besoinId());
        return "Proposition " + code + " refusée. Ta récolte reste en vente.";
    }

    @Transactional
    public Commande affecterTransport(UUID commandeId, UUID transporteurId) {
        Acteur transporteur = serviceActeurs.parId(transporteurId);
        if (transporteur.role() != Role.TRANSPORTEUR) {
            throw new IllegalArgumentException("cet acteur n'est pas un transporteur");
        }
        UUID ancienId = serviceCommande.parId(commandeId).transporteurId();
        Commande commande = serviceCommande.affecterTransport(commandeId, transporteurId);
        Besoin besoin = serviceMarche.besoin(commande.besoinId());
        boolean reaffectation = ancienId != null && !ancienId.equals(transporteurId);
        if (reaffectation) {
            passerelle.envoyer(serviceActeurs.parId(ancienId).telephone(), "Livraison "
                    + commande.reference() + " retirée : elle est confiée à un autre transporteur.");
        }
        passerelle.envoyer(transporteur.telephone(), "Livraison " + commande.reference() + " : "
                + commande.quantite() + " de " + besoin.filiere().libelle() + " à "
                + besoin.lieuLivraison().nom() + ". Connecte-toi pour livrer.");
        notifications.creer(commande.acheteurId(),
                (reaffectation ? "Transport réaffecté à " : "Transport affecté à ") + transporteur.nom()
                        + " pour la commande " + commande.reference() + ".",
                "/commandes/" + commande.id());
        return commande;
    }

    @Transactional
    public Commande declarerLivraison(UUID commandeId, UUID deposantId, PiecesLivraison pieces) {
        Commande commande = serviceCommande.declarerLivraison(commandeId, deposantId, pieces);
        notifications.creer(commande.acheteurId(),
                "La livraison " + commande.reference()
                        + " a été déclarée avec photos et signature. Constatez la réception.",
                "/commandes/" + commande.id());
        return commande;
    }

    @Transactional
    public Commande constaterReception(UUID commandeId, Kilogrammes poidsConforme,
                                       Kilogrammes poidsRebute) {
        Commande commande = serviceCommande.constaterReception(commandeId, poidsConforme, poidsRebute);
        Acteur producteur = serviceActeurs.parId(commande.producteurId());
        informer(producteur, "Livraison " + commande.reference()
                + " reçue : " + commande.poidsConforme() + " conformes, "
                + commande.montantDu() + " à verser sous 2h sauf contestation.");
        return commande;
    }

    @Transactional
    public Commande contester(UUID commandeId, String motif) {
        return serviceCommande.contester(commandeId, motif);
    }

    @Transactional
    public Commande arbitrer(UUID commandeId, Kilogrammes poidsConforme, Kilogrammes poidsRebute,
                             String motif) {
        Commande commande = serviceCommande.arbitrer(commandeId, poidsConforme, poidsRebute, motif);
        appliquerFiabilite(commande);
        prevenirDuPaiement(commande);
        return commande;
    }

    @Transactional
    public Commande annuler(UUID commandeId, String motif) {
        Commande commande = serviceCommande.parId(commandeId);
        boolean penalisee = commande.annulationPenalisee();
        serviceCommande.annuler(commandeId, motif);
        serviceMarche.liberer(commande.offreId());

        if (penalisee) {
            Acteur producteur = serviceActeurs.parId(commande.producteurId());
            serviceActeurs.ajusterFiabilite(producteur.id(),
                    calculFiabilite.apresAnnulationTardive(producteur.indiceFiabilite()));
        }
        return commande;
    }

    @Transactional
    public List<Commande> solderCeQuiEstEchu() {
        List<Commande> soldees = serviceCommande.solderCeQuiEstEchu();
        for (Commande commande : soldees) {
            appliquerFiabilite(commande);
            prevenirDuPaiement(commande);
        }
        return soldees;
    }

    private void appliquerFiabilite(Commande commande) {
        Acteur producteur = serviceActeurs.parId(commande.producteurId());
        serviceActeurs.ajusterFiabilite(producteur.id(),
                calculFiabilite.apresLivraison(producteur.indiceFiabilite(), commande.tauxConformite()));
    }

    private void prevenirDuPaiement(Commande commande) {
        Acteur producteur = serviceActeurs.parId(commande.producteurId());
        informer(producteur, "Commande " + commande.reference()
                + " soldée : " + commande.montantDu() + " te sont dus.");
    }

    @Transactional
    public void informerProducteur(UUID producteurId, String message) {
        informer(serviceActeurs.parId(producteurId), message);
    }

    private void informer(Acteur producteur, String message) {
        if (producteur.peutSeConnecter()) {
            notifications.creer(producteur.id(), message, "/agriculteur/commandes");
        }
        if (producteur.canalContact() == CanalContact.APPEL) {
            appels.creer(producteur.id(), message, null);
        } else {
            passerelle.envoyer(producteur.telephone(), message);
        }
    }

    @Transactional
    public String repondreParAgent(UUID appelId, boolean accepte, UUID agentId, String note,
                                   boolean luAuProducteur) {
        TacheAppel appel = appels.parId(appelId);
        if (appel.codeProposition() == null) {
            throw new IllegalArgumentException("cet appel n'attend pas de réponse du producteur");
        }
        if (!luAuProducteur) {
            throw new IllegalArgumentException(
                    "lisez la proposition au producteur avant d'enregistrer sa réponse");
        }
        String aDire = repondreParSms(appel.codeProposition(), accepte, appel.producteurId());
        appels.cloturer(appelId, agentId, accepte ? "ACCEPTEE" : "REFUSEE", note, true);
        return aDire;
    }

    @Transactional
    public void cloturerAppel(UUID appelId, UUID agentId, String note) {
        appels.cloturer(appelId, agentId, "APPEL_FAIT", note, true);
    }

    @Transactional
    public Offre declarerOffreParRelais(UUID producteurId, Filiere filiere, BigDecimal nombre, Contenant contenant,
                                        BigDecimal poidsContenant, BigDecimal prixParContenant, Qualite qualite) {
        if (serviceActeurs.parId(producteurId).peutSeConnecter()) {
            throw new IllegalStateException("cet agriculteur utilise l'application, il déclare lui-même ses offres");
        }
        return declarerOffrePour(producteurId, filiere, nombre, contenant, poidsContenant, prixParContenant,
                qualite, LocalDate.now(), "APPEL");
    }

    @Transactional
    public Offre declarerOffreParProducteur(UUID producteurId, Filiere filiere, BigDecimal nombre,
                                            Contenant contenant, BigDecimal poidsContenant,
                                            BigDecimal prixParContenant, Qualite qualite, LocalDate disponibleLe) {
        LocalDate aujourdHui = LocalDate.now();
        if (disponibleLe == null || disponibleLe.isBefore(aujourdHui)) {
            disponibleLe = aujourdHui;
        }
        if (disponibleLe.isAfter(aujourdHui.plusDays(HORIZON_ANNONCE_JOURS))) {
            throw new IllegalArgumentException("une récolte s'annonce au plus " + HORIZON_ANNONCE_JOURS
                    + " jours à l'avance");
        }
        return declarerOffrePour(producteurId, filiere, nombre, contenant, poidsContenant, prixParContenant,
                qualite, disponibleLe, "WEB");
    }

    @Transactional
    public Offre repondreADemande(UUID producteurId, UUID besoinId, BigDecimal nombre, Contenant contenant,
                                  BigDecimal poidsContenant, BigDecimal prixParContenant, Qualite qualite,
                                  LocalDate disponibleLe) {
        Besoin besoin = serviceMarche.besoin(besoinId);
        if (besoin.statut() != StatutBesoin.OUVERT) {
            throw new IllegalStateException("cette demande n'est plus ouverte");
        }
        boolean dejaRepondu = serviceMarche.reponsesDuProducteurAuBesoin(producteurId, besoinId).stream()
                .anyMatch(o -> o.reponseEnAttente() || o.statut() == StatutOffre.RESERVEE);
        if (dejaRepondu) {
            throw new IllegalStateException("tu as déjà répondu à cette demande");
        }
        Offre offre = declarerOffreParProducteur(producteurId, besoin.filiere(), nombre, contenant, poidsContenant,
                prixParContenant, qualite, disponibleLe);
        serviceMarche.lierAuBesoin(offre.id(), besoinId);
        notifications.creer(besoin.acheteurId(), serviceActeurs.parId(producteurId).nom() + " répond à ta demande : "
                        + Affichage.quantiteDe(offre.quantiteDisponible(), besoin.filiere().libelle()) + " à "
                        + Affichage.fcfa(offre.prixDemandeParKg()) + " le kilo.",
                "/besoins/" + besoinId);
        return offre;
    }

    @Transactional
    public Offre vendreSurDemandeParSms(UUID producteurId, String codeDemande, Kilogrammes quantite,
                                        BigDecimal prixParKg) {
        Besoin besoin = serviceMarche.besoinParCode(codeDemande);
        BigDecimal kilos = quantite == null ? besoin.quantite().valeur() : quantite.valeur();
        BigDecimal prix = prixParKg == null ? besoin.prixCibleParKg().valeur() : prixParKg;
        return repondreADemande(producteurId, besoin.id(), kilos, Contenant.KG, null, prix,
                besoin.qualiteMinimale(), LocalDate.now());
    }

    @Transactional
    public Commande accepterReponse(UUID besoinId, String referenceOffre) {
        Besoin besoin = serviceMarche.besoin(besoinId);
        Offre offre = reponseAuBesoin(besoinId, referenceOffre);
        Kilogrammes quantite = offre.quantiteDisponible().couvre(besoin.quantite())
                ? besoin.quantite()
                : offre.quantiteDisponible();
        serviceMarche.reserver(offre.id());
        Proposition proposition = serviceCommande.proposer(besoinId, offre.id(), besoin.acheteurId(),
                offre.producteurId(), quantite, offre.prixDemandeParKg());
        Commande commande = serviceCommande.accepter(proposition.code(), offre.producteurId());
        Acteur producteur = serviceActeurs.parId(offre.producteurId());
        informer(producteur, serviceActeurs.parId(besoin.acheteurId()).nom() + " accepte ta réponse : commande "
                + commande.reference() + ", " + Affichage.quantiteDe(commande.quantite(), besoin.filiere().libelle())
                + ". Le transport suit.");
        return commande;
    }

    @Transactional
    public Offre refuserReponse(UUID besoinId, String referenceOffre) {
        Besoin besoin = serviceMarche.besoin(besoinId);
        Offre offre = reponseAuBesoin(besoinId, referenceOffre);
        serviceMarche.refuserReponse(offre.id());
        informer(serviceActeurs.parId(offre.producteurId()), serviceActeurs.parId(besoin.acheteurId()).nom()
                + " n'a pas retenu ta réponse pour " + besoin.filiere().libelle()
                + ". Ta récolte reste en vente pour les autres acheteurs.");
        return offre;
    }

    private Offre reponseAuBesoin(UUID besoinId, String referenceOffre) {
        Offre offre = serviceMarche.offreParReference(referenceOffre);
        if (!besoinId.equals(offre.besoinId())) {
            throw new IllegalArgumentException("cette offre ne répond pas à cette demande");
        }
        if (!offre.reponseEnAttente()) {
            throw new IllegalStateException("cette réponse n'attend plus de décision");
        }
        return offre;
    }

    private static final int HORIZON_ANNONCE_JOURS = 90;

    private Offre declarerOffrePour(UUID producteurId, Filiere filiere, BigDecimal nombre, Contenant contenant,
                                    BigDecimal poidsContenant, BigDecimal prixParContenant, Qualite qualite,
                                    LocalDate disponibleLe, String canal) {
        Acteur producteur = serviceActeurs.parId(producteurId);
        if (producteur.role() != Role.PRODUCTEUR) {
            throw new IllegalArgumentException("cet acteur n'est pas un producteur");
        }
        if (nombre == null || prixParContenant == null || nombre.signum() <= 0 || prixParContenant.signum() <= 0) {
            throw new IllegalArgumentException("la quantité et le prix doivent être positifs");
        }
        BigDecimal poidsKg = contenant.poidsKg(poidsContenant);
        LieuConnu zone = LieuConnu.chercher(producteur.zone()).orElseThrow(() -> new IllegalStateException(
                "la zone du producteur n'est pas reconnue : corrige-la dans le profil"));
        BigDecimal prixParKg = prixParContenant.divide(poidsKg, 2, RoundingMode.HALF_UP);
        Offre offre = serviceMarche.declarerOffre(producteurId, filiere, Kilogrammes.de(nombre.multiply(poidsKg)),
                qualite, Fcfa.de(prixParKg), disponibleLe, zone.lieu(), producteur.indiceFiabilite(), canal);
        return serviceMarche.conditionnerOffre(offre.id(), contenant, poidsKg);
    }
}
