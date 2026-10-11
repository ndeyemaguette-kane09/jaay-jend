package sn.agricol.app.web;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.securite.AccesRefuseException;
import sn.agricol.app.securite.ActeurAuthentifie;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.app.transaction.ServiceTransaction;
import sn.agricol.commande.Commande;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.StatutOffre;
import sn.agricol.marche.domaine.Correspondance;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;
import sn.agricol.shared.Contenant;

@Controller
@RequestMapping("/besoins")
public class ControleurBesoins {

    public record ReponseVue(Offre offre, String producteur, String photoProducteur, int fiabilite, String image,
                             boolean photoReelle, String quantite, String prix, String prixParKg,
                             String disponibilite) {}

    private final ServiceMarche serviceMarche;
    private final ServiceCommande serviceCommande;
    private final ServiceActeurs serviceActeurs;
    private final ServiceTransaction serviceTransaction;
    private final ImagesProduits images;
    private final ActeurCourant acteurCourant;

    public ControleurBesoins(ServiceMarche serviceMarche, ServiceCommande serviceCommande,
                             ServiceActeurs serviceActeurs, ServiceTransaction serviceTransaction,
                             ImagesProduits images, ActeurCourant acteurCourant) {
        this.images = images;
        this.serviceMarche = serviceMarche;
        this.serviceCommande = serviceCommande;
        this.serviceActeurs = serviceActeurs;
        this.serviceTransaction = serviceTransaction;
        this.acteurCourant = acteurCourant;
    }

    @ModelAttribute("filieres")
    public Filiere[] filieres() { return Filiere.values(); }

    @ModelAttribute("contenants")
    public Contenant[] contenants() { return Contenant.values(); }

    @ModelAttribute("qualites")
    public Qualite[] qualites() { return Qualite.values(); }

    @ModelAttribute("lieux")
    public LieuConnu[] lieux() { return LieuConnu.values(); }

    @GetMapping("/nouveau")
    public String formulaire(Model modele) {
        modele.addAttribute("formulaire", new FormulaireBesoin());
        return "besoin-nouveau";
    }

    @PostMapping
    public String publier(@Valid @ModelAttribute("formulaire") FormulaireBesoin formulaire,
                          BindingResult erreurs, Model modele) {
        if (erreurs.hasErrors()) {
            return "besoin-nouveau";
        }

        ActeurAuthentifie connecte = acteurCourant.exiger();

        BigDecimal poidsKg;
        try {
            poidsKg = formulaire.getContenant().poidsKg(formulaire.getPoidsContenant());
        } catch (IllegalArgumentException e) {
            erreurs.rejectValue("poidsContenant", "poids", Character.toUpperCase(e.getMessage().charAt(0))
                    + e.getMessage().substring(1) + ".");
            modele.addAttribute("messageErreur", Character.toUpperCase(e.getMessage().charAt(0))
                    + e.getMessage().substring(1) + ".");
            return "besoin-nouveau";
        }
        Kilogrammes quantite = Kilogrammes.de(formulaire.getQuantite().multiply(poidsKg));
        BigDecimal prixParKg = formulaire.getPrixCibleParUnite().divide(poidsKg, 2, RoundingMode.HALF_UP);

        Besoin besoin = serviceMarche.publierBesoin(connecte.id(), formulaire.getFiliere(), quantite,
                formulaire.getQualiteMinimale(), Fcfa.de(prixParKg), formulaire.getDebutFenetre(),
                formulaire.getFinFenetre(), formulaire.getLieuLivraison().lieu(),
                formulaire.getRayonMaximalKm());
        serviceMarche.conditionnerBesoin(besoin.id(), formulaire.getContenant(), poidsKg);

        return "redirect:/besoins/" + besoin.id();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable("id") UUID id, Model modele) {
        modele.addAttribute("besoin", exigerAcces(id));
        modele.addAttribute("besoinId", id);
        modele.addAttribute("propositions", serviceCommande.propositionsDuBesoin(id));
        modele.addAttribute("correspondances", correspondancesHorsReponses(id));
        modele.addAttribute("reponses", serviceMarche.reponsesAuBesoin(id).stream()
                .filter(Offre::reponseEnAttente)
                .map(this::vueReponse)
                .toList());
        return "besoin-detail";
    }

    @PostMapping("/{id}/reponses/{reference}/accepter")
    public String accepterReponse(@PathVariable("id") UUID id, @PathVariable("reference") String reference,
                                  RedirectAttributes attributs) {
        exigerAcces(id);
        try {
            Commande commande = serviceTransaction.accepterReponse(id, reference);
            return "redirect:/commandes/" + commande.id();
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/besoins/" + id;
        }
    }

    @PostMapping("/{id}/reponses/{reference}/refuser")
    public String refuserReponse(@PathVariable("id") UUID id, @PathVariable("reference") String reference,
                                 RedirectAttributes attributs) {
        exigerAcces(id);
        try {
            Offre offre = serviceTransaction.refuserReponse(id, reference);
            attributs.addFlashAttribute("message", "Réponse de " + serviceActeurs.parId(offre.producteurId()).nom()
                    + " écartée. Il en est prévenu.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/besoins/" + id;
    }

    private List<Correspondance> correspondancesHorsReponses(UUID besoinId) {
        Set<String> reponses = serviceMarche.reponsesAuBesoin(besoinId).stream()
                .map(Offre::reference)
                .collect(Collectors.toSet());
        return serviceMarche.correspondances(besoinId).stream()
                .filter(c -> !reponses.contains(c.referenceOffre()))
                .toList();
    }

    private ReponseVue vueReponse(Offre offre) {
        Acteur producteur = serviceActeurs.parId(offre.producteurId());
        boolean disponible = !offre.disponibleLe().isAfter(LocalDate.now());
        return new ReponseVue(offre, producteur.nom(), images.acteur(producteur), producteur.indiceFiabilite(),
                images.offre(offre), images.photoReelle(offre), Affichage.quantite(offre), Affichage.prixUnite(offre),
                Affichage.fcfa(offre.prixDemandeParKg()) + " le kilo",
                disponible ? "disponible maintenant" : "prêt le " + Affichage.dateCourte(offre.disponibleLe()));
    }

    @GetMapping("/{id}/correspondances")
    public String rafraichirCorrespondances(@PathVariable("id") UUID id, Model modele) {
        exigerAcces(id);
        modele.addAttribute("besoinId", id);
        modele.addAttribute("correspondances", correspondancesHorsReponses(id));
        return "fragments/correspondances :: liste";
    }

    private Besoin exigerAcces(UUID besoinId) {
        Besoin besoin = serviceMarche.besoin(besoinId);
        ActeurAuthentifie connecte = acteurCourant.exiger();
        if (!connecte.estAdmin() && !besoin.acheteurId().equals(connecte.id())) {
            throw new AccesRefuseException("cette demande n'est pas à toi");
        }
        return besoin;
    }
}
