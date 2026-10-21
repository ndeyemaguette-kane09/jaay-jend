package sn.agricol.marche;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.marche.domaine.Correspondance;
import sn.agricol.marche.domaine.Lieu;
import sn.agricol.marche.domaine.MoteurCorrespondance;
import sn.agricol.shared.Contenant;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;
import sn.agricol.shared.evenement.BesoinPublie;
import sn.agricol.shared.evenement.OffreDeclaree;
import sn.agricol.shared.outbox.PublicateurEvenements;

@Service
public class ServiceMarche {

    private final DepotBesoins depotBesoins;
    private final DepotOffres depotOffres;
    private final MoteurCorrespondance moteur;
    private final GenerateurReference references;
    private final PublicateurEvenements publicateur;

    public ServiceMarche(DepotBesoins depotBesoins, DepotOffres depotOffres, MoteurCorrespondance moteur,
                         GenerateurReference references, PublicateurEvenements publicateur) {
        this.depotBesoins = depotBesoins;
        this.depotOffres = depotOffres;
        this.moteur = moteur;
        this.references = references;
        this.publicateur = publicateur;
    }

    @Transactional
    public Besoin publierBesoin(UUID acheteurId, Filiere filiere, Kilogrammes quantite, Qualite qualiteMinimale,
                                Fcfa prixCibleParKg, LocalDate debutFenetre, LocalDate finFenetre,
                                Lieu lieuLivraison, int rayonMaximalKm) {
        Besoin nouveau = new Besoin(acheteurId, filiere, quantite, qualiteMinimale,
                prixCibleParKg, debutFenetre, finFenetre, lieuLivraison, rayonMaximalKm);
        nouveau.attribuerCode(codeDemandeLibre());
        Besoin besoin = depotBesoins.save(nouveau);
        publicateur.publier(new BesoinPublie(besoin.id(), acheteurId, filiere.name(),
                quantite.valeur(), prixCibleParKg.valeur(), Instant.now()));
        return besoin;
    }

    @Transactional
    public Offre declarerOffre(UUID producteurId, Filiere filiere, Kilogrammes quantite, Qualite qualite,
                               Fcfa prixParKg, LocalDate disponibleLe, Lieu lieuEnlevement,
                               int indiceFiabilite, String canal) {
        Offre offre = depotOffres.save(new Offre(references.suivante("OF-"), producteurId, filiere, quantite,
                qualite, prixParKg, disponibleLe, lieuEnlevement, indiceFiabilite, canal));
        publicateur.publier(new OffreDeclaree(offre.id(), producteurId, filiere.name(),
                quantite.valeur(), prixParKg.valeur(), canal, Instant.now()));
        return offre;
    }

    @Transactional(readOnly = true)
    public List<Correspondance> correspondances(UUID besoinId) {
        Besoin besoin = depotBesoins.findById(besoinId)
                .orElseThrow(() -> new IllegalArgumentException("besoin inconnu : " + besoinId));
        List<Offre> candidates = depotOffres.findByFiliereAndStatut(besoin.filiere(), StatutOffre.DISPONIBLE);
        return moteur.classer(besoin, candidates);
    }

    @Transactional(readOnly = true)
    public List<Correspondance> correspondancesRetenues(UUID besoinId) {
        return correspondances(besoinId).stream().filter(Correspondance::retenue).toList();
    }

    @Transactional(readOnly = true)
    public List<Besoin> besoinsOuverts() {
        return depotBesoins.findByStatutOrderByCreeLeDesc(StatutBesoin.OUVERT);
    }

    @Transactional(readOnly = true)
    public List<Besoin> besoinsOuvertsDe(UUID acheteurId) {
        return depotBesoins.findByAcheteurIdAndStatutOrderByCreeLeDesc(acheteurId, StatutBesoin.OUVERT);
    }

    @Transactional(readOnly = true)
    public List<Offre> offresDisponibles() {
        return depotOffres.findByStatutOrderByCreeLeDesc(StatutOffre.DISPONIBLE);
    }

    @Transactional
    public Offre lierAuBesoin(UUID offreId, UUID besoinId) {
        Offre offre = offre(offreId);
        offre.repondreA(besoinId);
        return offre;
    }

    @Transactional
    public Offre conditionnerOffre(UUID offreId, Contenant contenant, BigDecimal poidsKg) {
        Offre offre = offre(offreId);
        offre.conditionner(contenant, poidsKg);
        return offre;
    }

    @Transactional
    public Besoin conditionnerBesoin(UUID besoinId, Contenant contenant, BigDecimal poidsKg) {
        Besoin besoin = besoin(besoinId);
        besoin.conditionner(contenant, poidsKg);
        return besoin;
    }

    @Transactional
    public Offre refuserReponse(UUID offreId) {
        Offre offre = offre(offreId);
        offre.refuserReponse();
        return offre;
    }

    @Transactional
    public Offre attacherPhoto(UUID offreId, String cle) {
        Offre offre = offre(offreId);
        offre.attacherPhoto(cle);
        return offre;
    }

    @Transactional(readOnly = true)
    public List<Offre> reponsesAuBesoin(UUID besoinId) {
        return depotOffres.findByBesoinIdOrderByCreeLeDesc(besoinId);
    }

    @Transactional(readOnly = true)
    public List<Offre> reponsesDuProducteurAuBesoin(UUID producteurId, UUID besoinId) {
        return depotOffres.findByProducteurIdAndBesoinId(producteurId, besoinId);
    }

    @Transactional(readOnly = true)
    public List<Offre> offresDe(UUID producteurId) {
        return depotOffres.findByProducteurIdOrderByCreeLeDesc(producteurId);
    }

    @Transactional
    public Offre reserver(UUID offreId) {
        Offre offre = offre(offreId);
        offre.reserver();
        return offre;
    }

    @Transactional
    public Offre perimer(UUID offreId) {
        Offre offre = offre(offreId);
        offre.perimer();
        return offre;
    }

    @Transactional
    public Offre noterAlertePeremption(UUID offreId, Instant maintenant) {
        Offre offre = offre(offreId);
        offre.noterAlertePeremption(maintenant);
        return offre;
    }

    @Transactional
    public Offre liberer(UUID offreId) {
        Offre offre = offre(offreId);
        offre.liberer();
        return offre;
    }

    @Transactional(readOnly = true)
    public Offre offre(UUID id) {
        return depotOffres.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("offre inconnue : " + id));
    }

    @Transactional(readOnly = true)
    public Offre offreParReference(String reference) {
        return depotOffres.findByReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("offre inconnue : " + reference));
    }

    @Transactional(readOnly = true)
    public Besoin besoinParCode(String code) {
        return depotBesoins.findByCode(code == null ? "" : code.trim().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("demande inconnue : " + code));
    }

    private String codeDemandeLibre() {
        String code;
        do {
            code = references.suivante("D");
        } while (depotBesoins.existsByCode(code));
        return code;
    }

    @Transactional(readOnly = true)
    public Besoin besoin(UUID id) {
        return depotBesoins.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("besoin inconnu : " + id));
    }
}
