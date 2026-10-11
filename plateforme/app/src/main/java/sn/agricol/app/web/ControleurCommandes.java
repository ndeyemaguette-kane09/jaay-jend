package sn.agricol.app.web;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sn.agricol.app.securite.AccesRefuseException;
import sn.agricol.acteurs.ProfilTransporteur;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.securite.ActeurAuthentifie;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.app.transaction.ServiceTransaction;
import sn.agricol.commande.Commande;
import sn.agricol.commande.ContenuPreuve;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.StatutCommande;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.shared.Kilogrammes;

@Controller
public class ControleurCommandes {

    public record Pas(String titre, String detail, String etat) {}

    public record Consultation(String admin, String quand) {}

    public record OptionTransporteur(UUID id, String libelle) {}

    private static final DateTimeFormatter HEURE_LIVRAISON = DateTimeFormatter
            .ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE).withZone(ZoneId.of("Africa/Dakar"));

    private final ServiceTransaction serviceTransaction;
    private final ServiceCommande serviceCommande;
    private final ServiceMarche serviceMarche;
    private final ServiceActeurs serviceActeurs;
    private final PresentationCommandes presentation;
    private final ActeurCourant acteurCourant;

    public ControleurCommandes(ServiceTransaction serviceTransaction, ServiceCommande serviceCommande,
                               ServiceMarche serviceMarche, ServiceActeurs serviceActeurs,
                               PresentationCommandes presentation, ActeurCourant acteurCourant) {
        this.serviceTransaction = serviceTransaction;
        this.serviceCommande = serviceCommande;
        this.serviceMarche = serviceMarche;
        this.serviceActeurs = serviceActeurs;
        this.presentation = presentation;
        this.acteurCourant = acteurCourant;
    }

    @PostMapping("/besoins/{id}/propositions")
    public String proposer(@PathVariable("id") UUID besoinId,
                           @RequestParam("offre") String referenceOffre) {
        exigerAccesAuBesoin(besoinId);
        serviceTransaction.proposer(besoinId, referenceOffre);
        return "redirect:/besoins/" + besoinId;
    }

    @GetMapping("/commandes")
    public String liste(Model modele) {
        ActeurAuthentifie connecte = acteurCourant.exiger();
        if (connecte.estAdmin()) {
            return "redirect:/admin";
        }
        modele.addAttribute("commandes", presentation.vues(serviceCommande.commandesDe(connecte.id())));
        return "commandes";
    }

    @GetMapping("/commandes/{id}")
    public String detail(@PathVariable("id") UUID id, Model modele) {
        Commande commande = exigerAcces(id);
        ActeurAuthentifie connecte = acteurCourant.exiger();
        boolean admin = connecte.estAdmin();
        boolean detailComplet = !admin || commande.motifContestation() != null;

        modele.addAttribute("commande", commande);
        modele.addAttribute("vue", presentation.vue(commande));
        modele.addAttribute("admin", admin);
        modele.addAttribute("detailComplet", detailComplet);
        modele.addAttribute("suivi", suivi(commande, presentation.vue(commande), admin));
        modele.addAttribute("preuves", detailComplet ? serviceCommande.preuvesDe(id) : List.of());
        if (detailComplet && commande.livreeLe() != null) {
            modele.addAttribute("livreeLe", HEURE_LIVRAISON.format(commande.livreeLe()));
        }
        if (admin) {
            if (detailComplet) {
                serviceCommande.enregistrerConsultation(id, connecte.id());
                modele.addAttribute("consultations", consultations(id));
            }
            modele.addAttribute("transporteurs", transporteursDisponibles());
        }
        return "commande-detail";
    }

    private List<Pas> suivi(Commande commande, CommandeVue vue, boolean admin) {
        StatutCommande statut = commande.statut();
        int courant = statut == StatutCommande.SOLDEE ? 5 : statut.rang() + 1;
        String transporteur = vue.transporteur() == null ? "le transporteur" : vue.transporteur();
        List<String> titres = List.of("Commande confirmée", "Transport", "Livraison", "Réception", "Paiement");
        List<String> details = new ArrayList<>();
        details.add(quand(commande.confirmeeLe()) + ", par " + vue.producteur());
        details.add(courant > 1 ? transporteur + " s'en charge"
                : admin ? "Choisis un transporteur juste en dessous" : "L'équipe choisit un transporteur");
        details.add(courant > 2 ? "Livré " + quand(commande.livreeLe()) + ", avec photos et signature"
                : transporteur + " apporte la marchandise à " + vue.lieuLivraison());
        details.add(courant > 3 ? "Reçu " + quand(commande.constateeLe())
                : admin ? "L'acheteur vérifie la marchandise"
                : "Vérifie la marchandise, puis indique le poids reçu juste en dessous");
        if (statut == StatutCommande.CONTESTEE) {
            details.add("Litige en cours : l'équipe examine le dossier et tranche");
        } else if (statut == StatutCommande.SOLDEE) {
            details.add("Terminé " + quand(commande.soldeeLe()));
        } else if (statut == StatutCommande.RECEPTION_CONSTATEE) {
            details.add(admin ? "Délai de contestation jusqu'au " + finDelai(commande)
                    : "Tu peux contester jusqu'au " + finDelai(commande) + ". Sinon, tout se termine tout seul");
        } else {
            details.add("Le producteur est payé une fois la marchandise reçue");
        }
        List<Pas> pas = new ArrayList<>();
        for (int i = 0; i < titres.size(); i++) {
            String etat = i < courant ? "faite" : i == courant ? "en-cours" : "a-venir";
            String detail = details.get(i);
            detail = detail.isEmpty() ? detail : Character.toUpperCase(detail.charAt(0)) + detail.substring(1);
            pas.add(new Pas(titres.get(i), detail, etat));
        }
        return pas;
    }

    private static String quand(java.time.Instant instant) {
        return instant == null ? "" : "le " + HEURE_LIVRAISON.format(instant);
    }

    private String finDelai(Commande commande) {
        return commande.finDelaiContestation() == null
                ? "la fin du délai"
                : HEURE_LIVRAISON.format(commande.finDelaiContestation());
    }

    private List<Consultation> consultations(UUID commandeId) {
        return serviceCommande.consultationsDe(commandeId).stream()
                .map(c -> new Consultation(serviceActeurs.parId(c.adminId()).nom(),
                        HEURE_LIVRAISON.format(c.consulteeLe())))
                .toList();
    }

    private void exigerAccesAuBesoin(UUID besoinId) {
        ActeurAuthentifie connecte = acteurCourant.exiger();
        if (!serviceMarche.besoin(besoinId).acheteurId().equals(connecte.id())) {
            throw new AccesRefuseException("cette demande n'est pas à toi");
        }
    }

    private Commande exigerAcces(UUID commandeId) {
        Commande commande = serviceCommande.parId(commandeId);
        ActeurAuthentifie connecte = acteurCourant.exiger();
        if (!connecte.estAdmin() && !commande.acheteurId().equals(connecte.id())) {
            throw new AccesRefuseException("cette commande n'est pas à toi");
        }
        return commande;
    }

    private Commande exigerAcheteur(UUID commandeId) {
        Commande commande = serviceCommande.parId(commandeId);
        if (!commande.acheteurId().equals(acteurCourant.exiger().id())) {
            throw new AccesRefuseException("seul l'acheteur peut effectuer cette action");
        }
        return commande;
    }

    @PostMapping("/commandes/{id}/transport")
    public String affecterTransport(@PathVariable("id") UUID id,
                                    @RequestParam("transporteur") UUID transporteurId,
                                    RedirectAttributes attributs) {
        exigerAdmin();
        try {
            serviceTransaction.affecterTransport(id, transporteurId);
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("messageErreur", e.getMessage());
        }
        return "redirect:/commandes/" + id;
    }

    private List<OptionTransporteur> transporteursDisponibles() {
        Map<UUID, ProfilTransporteur> profils = serviceActeurs.profilsTransporteurs();
        return serviceActeurs.tous().stream()
                .filter(acteur -> acteur.role() == Role.TRANSPORTEUR)
                .filter(acteur -> profils.get(acteur.id()) == null || profils.get(acteur.id()).disponible())
                .map(acteur -> {
                    ProfilTransporteur profil = profils.get(acteur.id());
                    String resume = profil == null ? "" : profil.resume();
                    return new OptionTransporteur(acteur.id(), acteur.nom() + " (" + acteur.telephone().format()
                            + ")" + (resume.isEmpty() ? "" : ", " + resume));
                })
                .toList();
    }

    private void exigerAdmin() {
        if (!acteurCourant.exiger().estAdmin()) {
            throw new AccesRefuseException("cette action est réservée à l'administration");
        }
    }

    @GetMapping("/commandes/{id}/preuves/{preuveId}")
    public ResponseEntity<byte[]> preuve(@PathVariable("id") UUID id,
                                         @PathVariable("preuveId") UUID preuveId) {
        Commande commande = exigerAcces(id);
        if (acteurCourant.exiger().estAdmin() && commande.motifContestation() == null) {
            throw new AccesRefuseException("les preuves ne sont visibles qu'en cas de contestation");
        }
        ContenuPreuve contenu = serviceCommande.contenuPreuve(id, preuveId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contenu.typeMime()))
                .body(contenu.octets());
    }

    @PostMapping("/commandes/{id}/reception")
    public String constaterReception(@PathVariable("id") UUID id,
                                     @RequestParam("poidsConforme") BigDecimal poidsConforme,
                                     @RequestParam("poidsRebute") BigDecimal poidsRebute) {
        exigerAcheteur(id);
        serviceTransaction.constaterReception(id, Kilogrammes.de(poidsConforme),
                Kilogrammes.de(poidsRebute));
        return "redirect:/commandes/" + id;
    }

    @PostMapping("/commandes/{id}/contestation")
    public String contester(@PathVariable("id") UUID id, @RequestParam("motif") String motif) {
        exigerAcheteur(id);
        serviceTransaction.contester(id, motif);
        return "redirect:/commandes/" + id;
    }

    @PostMapping("/commandes/{id}/arbitrage")
    public String arbitrer(@PathVariable("id") UUID id,
                           @RequestParam("poidsConforme") BigDecimal poidsConforme,
                           @RequestParam("poidsRebute") BigDecimal poidsRebute,
                           @RequestParam("motif") String motif) {
        exigerAdmin();
        serviceTransaction.arbitrer(id, Kilogrammes.de(poidsConforme), Kilogrammes.de(poidsRebute), motif);
        return "redirect:/commandes/" + id;
    }

    @PostMapping("/commandes/{id}/annulation")
    public String annuler(@PathVariable("id") UUID id, @RequestParam("motif") String motif) {
        exigerAcheteur(id);
        Commande commande = serviceTransaction.annuler(id, motif);
        return "redirect:/commandes/" + commande.id();
    }
}
