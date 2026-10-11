package sn.agricol.commande;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.commande.domaine.ControlePreuves;
import sn.agricol.commande.domaine.PiecesLivraison;
import sn.agricol.commande.domaine.Reglement;
import sn.agricol.commande.domaine.ReglementLivraison;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.evenement.CommandeAnnulee;
import sn.agricol.shared.evenement.CommandeConfirmee;
import sn.agricol.shared.evenement.LivraisonDeclaree;
import sn.agricol.shared.evenement.PaiementLibere;
import sn.agricol.shared.evenement.PropositionEnvoyee;
import sn.agricol.shared.evenement.ReceptionConstatee;
import sn.agricol.shared.evenement.ReceptionContestee;
import sn.agricol.shared.outbox.PublicateurEvenements;

@Service
public class ServiceCommande {

    private final DepotPropositions depotPropositions;
    private final DepotCommandes depotCommandes;
    private final DepotPreuves depotPreuves;
    private final DepotConsultations depotConsultations;
    private final StockagePreuves stockage;
    private final ReglementLivraison reglement;
    private final GenerateurCode codes;
    private final PublicateurEvenements publicateur;

    public ServiceCommande(DepotPropositions depotPropositions, DepotCommandes depotCommandes,
                           DepotPreuves depotPreuves, DepotConsultations depotConsultations,
                           StockagePreuves stockage,
                           ReglementLivraison reglement, GenerateurCode codes,
                           PublicateurEvenements publicateur) {
        this.depotPropositions = depotPropositions;
        this.depotCommandes = depotCommandes;
        this.depotPreuves = depotPreuves;
        this.depotConsultations = depotConsultations;
        this.stockage = stockage;
        this.reglement = reglement;
        this.codes = codes;
        this.publicateur = publicateur;
    }

    @Transactional
    public Proposition proposer(UUID besoinId, UUID offreId, UUID acheteurId, UUID producteurId,
                                Kilogrammes quantite, Fcfa prixParKg) {
        Proposition proposition = depotPropositions.save(new Proposition(codes.suivant(), besoinId,
                offreId, acheteurId, producteurId, quantite, prixParKg));
        publicateur.publier(new PropositionEnvoyee(proposition.id(), proposition.code(), producteurId,
                besoinId, offreId, Instant.now()));
        return proposition;
    }

    @Transactional
    public Commande accepter(String code, UUID producteurId) {
        Proposition proposition = parCode(code);
        proposition.exigerProducteurDestinataire(producteurId);
        proposition.accepter();

        Commande commande = depotCommandes.save(new Commande(codes.suivant(), proposition));
        publicateur.publier(new CommandeConfirmee(commande.id(), commande.reference(),
                commande.acheteurId(), commande.producteurId(), commande.offreId(),
                commande.quantite().valeur(), commande.montantInitial().valeur(), Instant.now()));
        return commande;
    }

    @Transactional
    public Proposition refuser(String code, UUID producteurId) {
        Proposition proposition = parCode(code);
        proposition.exigerProducteurDestinataire(producteurId);
        proposition.refuser();
        return proposition;
    }

    @Transactional
    public Commande affecterTransport(UUID commandeId, UUID transporteurId) {
        Commande commande = parId(commandeId);
        if (commande.statut() == StatutCommande.TRANSPORT_AFFECTE) {
            commande.reaffecterTransport(transporteurId);
        } else {
            commande.affecterTransport(transporteurId);
        }
        return commande;
    }

    @Transactional
    public Commande declarerLivraison(UUID commandeId, UUID deposantId, PiecesLivraison pieces) {
        Commande commande = parId(commandeId);
        ControlePreuves.verifier(pieces);
        commande.declarerLivree();

        for (byte[] photo : pieces.photos()) {
            deposer(commande, TypePreuve.PHOTO, photo, null, deposantId);
        }
        deposer(commande, TypePreuve.SIGNATURE, pieces.signature(), pieces.receptionnaire().strip(),
                deposantId);

        publicateur.publier(new LivraisonDeclaree(commande.id(), commande.reference(),
                commande.producteurId(), pieces.photos().size(), Instant.now()));
        return commande;
    }

    @Transactional
    public void enregistrerConsultation(UUID commandeId, UUID adminId) {
        depotConsultations.save(new ConsultationDossier(commandeId, adminId));
    }

    @Transactional(readOnly = true)
    public List<ConsultationDossier> consultationsDe(UUID commandeId) {
        return depotConsultations.findTop10ByCommandeIdOrderByConsulteeLeDesc(commandeId);
    }

    @Transactional(readOnly = true)
    public List<PreuveLivraison> preuvesDe(UUID commandeId) {
        return depotPreuves.findByCommandeIdOrderByDeposeeLeAsc(commandeId);
    }

    @Transactional(readOnly = true)
    public ContenuPreuve contenuPreuve(UUID commandeId, UUID preuveId) {
        PreuveLivraison preuve = depotPreuves.findByIdAndCommandeId(preuveId, commandeId)
                .orElseThrow(() -> new IllegalArgumentException("preuve inconnue : " + preuveId));
        byte[] octets = stockage.lire(preuve.cle());
        if (!ControlePreuves.empreinte(octets).equals(preuve.empreinte())) {
            throw new IllegalStateException("preuve altérée : " + preuveId);
        }
        return new ContenuPreuve(preuve.typeMime(), octets);
    }

    @Transactional
    public Commande constaterReception(UUID commandeId, Kilogrammes poidsConforme, Kilogrammes poidsRebute) {
        Commande commande = parId(commandeId);
        Reglement calcul = reglement.calculer(commande.quantite(), poidsConforme, poidsRebute,
                commande.prixParKg());
        commande.constaterReception(calcul, reglement.finDuDelaiDeContestation(Instant.now()));

        publicateur.publier(new ReceptionConstatee(commande.id(), commande.reference(),
                calcul.poidsConforme().valeur(), calcul.poidsRebute().valeur(),
                calcul.montantDu().valeur(), calcul.tauxConformite(), Instant.now()));
        return commande;
    }

    @Transactional
    public Commande contester(UUID commandeId, String motif) {
        Commande commande = parId(commandeId);
        if (reglement.delaiExpire(commande.constateeLe(), Instant.now())) {
            throw new IllegalStateException("le délai de contestation de deux heures est écoulé");
        }
        commande.contester(motif);
        publicateur.publier(new ReceptionContestee(commande.id(), commande.reference(), motif, Instant.now()));
        return commande;
    }

    @Transactional
    public Commande arbitrer(UUID commandeId, Kilogrammes poidsConformeRetenu,
                             Kilogrammes poidsRebuteRetenu, String motif) {
        Commande commande = parId(commandeId);
        Reglement calcul = reglement.calculer(commande.quantite(), poidsConformeRetenu,
                poidsRebuteRetenu, commande.prixParKg());
        commande.arbitrer(calcul, motif);
        publierPaiement(commande);
        return commande;
    }

    @Transactional
    public List<Commande> solderCeQuiEstEchu() {
        List<Commande> echues = depotCommandes.findByStatutAndFinDelaiContestationBefore(
                StatutCommande.RECEPTION_CONSTATEE, Instant.now());
        for (Commande commande : echues) {
            commande.solder();
            publierPaiement(commande);
        }
        return echues;
    }

    @Transactional
    public Commande annuler(UUID commandeId, String motif) {
        Commande commande = parId(commandeId);
        boolean penalisee = commande.annulationPenalisee();
        commande.annuler(motif);
        publicateur.publier(new CommandeAnnulee(commande.id(), commande.reference(),
                commande.producteurId(), motif, penalisee, Instant.now()));
        return commande;
    }

    @Transactional(readOnly = true)
    public Commande parId(UUID commandeId) {
        return depotCommandes.findById(commandeId)
                .orElseThrow(() -> new IllegalArgumentException("commande inconnue : " + commandeId));
    }

    @Transactional(readOnly = true)
    public Proposition parCode(String code) {
        return depotPropositions.findByCode(code.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("code inconnu : " + code));
    }

    @Transactional(readOnly = true)
    public List<Commande> toutes() { return depotCommandes.findAllByOrderByConfirmeeLeDesc(); }

    @Transactional(readOnly = true)
    public List<Commande> commandesDe(UUID acheteurId) {
        return depotCommandes.findByAcheteurIdOrderByConfirmeeLeDesc(acheteurId);
    }

    @Transactional(readOnly = true)
    public List<Commande> commandesDuTransporteur(UUID transporteurId) {
        return depotCommandes.findByTransporteurIdOrderByConfirmeeLeDesc(transporteurId);
    }

    @Transactional(readOnly = true)
    public List<Commande> commandesDuProducteur(UUID producteurId) {
        return depotCommandes.findByProducteurIdOrderByConfirmeeLeDesc(producteurId);
    }

    @Transactional(readOnly = true)
    public List<Proposition> propositionsEnAttenteDuProducteur(UUID producteurId) {
        return depotPropositions.findByProducteurIdAndStatutOrderByEnvoyeeLeDesc(producteurId,
                StatutProposition.ENVOYEE);
    }

    @Transactional(readOnly = true)
    public List<Proposition> propositionsDuBesoin(UUID besoinId) {
        return depotPropositions.findByBesoinIdOrderByEnvoyeeLeDesc(besoinId);
    }

    private void deposer(Commande commande, TypePreuve nature, byte[] contenu, String libelle,
                         UUID deposantId) {
        UUID preuveId = UUID.randomUUID();
        String cle = stockage.ecrire(commande.id(), preuveId, contenu);
        depotPreuves.save(new PreuveLivraison(preuveId, commande.id(), nature, cle, contenu, libelle,
                deposantId));
    }

    private void publierPaiement(Commande commande) {
        publicateur.publier(new PaiementLibere(commande.id(), commande.reference(),
                commande.producteurId(), commande.montantDu().valeur(),
                commande.tauxConformite(), Instant.now()));
    }

}
