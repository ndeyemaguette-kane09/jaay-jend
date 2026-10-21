package sn.agricol.acteurs;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.shared.NumeroTelephone;
import sn.agricol.shared.evenement.ActeurEnregistre;
import sn.agricol.shared.outbox.PublicateurEvenements;

@Service
public class ServiceActeurs {

    private final DepotActeurs depot;
    private final PublicateurEvenements publicateur;

    private final DepotProfilsTransporteur depotProfils;

    public ServiceActeurs(DepotActeurs depot, DepotProfilsTransporteur depotProfils,
                          PublicateurEvenements publicateur) {
        this.depot = depot;
        this.depotProfils = depotProfils;
        this.publicateur = publicateur;
    }

    @Transactional
    public Acteur enregistrer(String nom, String telephoneSaisi, Role role, String zone) {
        NumeroTelephone telephone = NumeroTelephone.de(telephoneSaisi);
        depot.findByTelephone(telephone.format()).ifPresent(existant -> {
            throw new IllegalStateException("numero deja enregistre : " + telephone.format());
        });
        Acteur acteur = depot.save(new Acteur(nom, telephone, role, zone));
        publicateur.publier(new ActeurEnregistre(acteur.id(), role.name(), telephone.format(), Instant.now()));
        return acteur;
    }

    @Transactional
    public Acteur inscrire(String nom, String telephoneSaisi, Role role, String zone, String empreinte) {
        if (!role.inscriptionLibre()) {
            throw new IllegalArgumentException("ce rôle ne s'ouvre pas par inscription");
        }
        if (nom == null || nom.isBlank() || nom.strip().length() > 120) {
            throw new IllegalArgumentException("le nom est obligatoire (120 caractères au plus)");
        }
        NumeroTelephone telephone = NumeroTelephone.de(telephoneSaisi);
        Acteur existant = depot.findByTelephone(telephone.format()).orElse(null);
        boolean producteurSmsQuiPasseAuWeb = existant != null && existant.role() == Role.PRODUCTEUR
                && role == Role.PRODUCTEUR && !existant.peutSeConnecter();
        Acteur acteur = producteurSmsQuiPasseAuWeb ? existant : enregistrer(nom.strip(), telephoneSaisi, role, zone);
        acteur.definirMotDePasse(empreinte);
        acteur.mettreEnAttente();
        return acteur;
    }

    @Transactional
    public Acteur validerInscription(UUID acteurId) {
        Acteur acteur = parId(acteurId);
        acteur.activer();
        return acteur;
    }

    @Transactional
    public Acteur refuserInscription(UUID acteurId) {
        Acteur acteur = parId(acteurId);
        acteur.refuser();
        if (acteur.role() == Role.PRODUCTEUR) {
            acteur.retirerAccesWeb();
            acteur.retablirSansAccesWeb();
        }
        return acteur;
    }

    @Transactional(readOnly = true)
    public List<Acteur> inscriptionsEnAttente() {
        return depot.findByStatutCompteOrderByCreeLeAsc(StatutCompte.EN_ATTENTE);
    }

    @Transactional(readOnly = true)
    public long nombreInscriptionsEnAttente() {
        return depot.countByStatutCompte(StatutCompte.EN_ATTENTE);
    }

    @Transactional
    public Acteur ouvrirAccesWeb(UUID acteurId, String empreinte) {
        Acteur acteur = parId(acteurId);
        acteur.definirMotDePasse(empreinte);
        acteur.verifier();
        return acteur;
    }

    @Transactional(readOnly = true)
    public java.util.List<Acteur> tous() { return depot.findAll(); }

    @Transactional
    public Acteur mettreAJourIdentite(UUID acteurId, String nom, String zone) {
        if (nom == null || nom.isBlank() || nom.strip().length() > 120) {
            throw new IllegalArgumentException("le nom est obligatoire (120 caractères au plus)");
        }
        Acteur acteur = parId(acteurId);
        acteur.renommer(nom.strip());
        acteur.changerZone(zone);
        return acteur;
    }

    @Transactional
    public Acteur changerPhoto(UUID acteurId, String cle) {
        Acteur acteur = parId(acteurId);
        acteur.changerPhoto(cle);
        return acteur;
    }

    @Transactional(readOnly = true)
    public ProfilTransporteur profilTransporteur(UUID acteurId) {
        return depotProfils.findById(acteurId).orElseGet(() -> new ProfilTransporteur(acteurId));
    }

    @Transactional(readOnly = true)
    public Map<UUID, ProfilTransporteur> profilsTransporteurs() {
        Map<UUID, ProfilTransporteur> profils = new HashMap<>();
        for (ProfilTransporteur profil : depotProfils.findAll()) {
            profils.put(profil.acteurId(), profil);
        }
        return profils;
    }

    @Transactional
    public ProfilTransporteur mettreAJourProfilTransporteur(UUID acteurId, String vehicule,
                                                           Integer capaciteKg, List<String> zones,
                                                           boolean disponible) {
        if (parId(acteurId).role() != Role.TRANSPORTEUR) {
            throw new IllegalStateException("ce profil ne concerne que les transporteurs");
        }
        if (vehicule != null && vehicule.strip().length() > 80) {
            throw new IllegalArgumentException("le type de véhicule est trop long (80 caractères au plus)");
        }
        if (capaciteKg != null && capaciteKg <= 0) {
            throw new IllegalArgumentException("la capacité doit être positive");
        }
        ProfilTransporteur profil = depotProfils.findById(acteurId)
                .orElseGet(() -> new ProfilTransporteur(acteurId));
        profil.mettreAJour(vehicule, capaciteKg, zones, disponible);
        return depotProfils.save(profil);
    }

    @Transactional
    public Acteur changerCanal(UUID acteurId, CanalContact canal) {
        Acteur acteur = parId(acteurId);
        if (acteur.role() != Role.PRODUCTEUR) {
            throw new IllegalStateException("le canal de contact ne concerne que les producteurs");
        }
        acteur.changerCanal(canal);
        return acteur;
    }

    @Transactional
    public Acteur ajusterFiabilite(UUID acteurId, int nouvelIndice) {
        Acteur acteur = parId(acteurId);
        acteur.ajusterFiabilite(nouvelIndice);
        return acteur;
    }

    @Transactional(readOnly = true)
    public Acteur parId(UUID acteurId) {
        return depot.findById(acteurId)
                .orElseThrow(() -> new IllegalStateException("acteur inconnu : " + acteurId));
    }

    @Transactional
    public Acteur changerTelephone(UUID acteurId, NumeroTelephone nouveau) {
        Acteur acteur = parId(acteurId);
        if (acteur.telephone().equals(nouveau)) {
            throw new IllegalArgumentException("c'est déjà son numéro");
        }
        if (depot.findByTelephone(nouveau.format()).isPresent()) {
            throw new IllegalStateException("ce numéro est déjà utilisé par un autre compte");
        }
        acteur.changerTelephone(nouveau);
        return acteur;
    }

    @Transactional(readOnly = true)
    public Optional<Acteur> chercherParTelephone(NumeroTelephone telephone) {
        return depot.findByTelephone(telephone.format());
    }

    @Transactional(readOnly = true)
    public Acteur parTelephone(String telephoneSaisi) {
        NumeroTelephone telephone = NumeroTelephone.de(telephoneSaisi);
        return depot.findByTelephone(telephone.format())
                .orElseThrow(() -> new IllegalStateException("numero inconnu : " + telephone.format()));
    }
}
