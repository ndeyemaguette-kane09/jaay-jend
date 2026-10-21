package sn.agricol.app.web;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.CanalContact;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.securite.AccesRefuseException;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.app.transaction.ServiceTransaction;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.notification.ServiceAppels;
import sn.agricol.notification.TacheAppel;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Qualite;
import sn.agricol.shared.Contenant;

@Controller
@RequestMapping("/relais")
public class ControleurRelais {

    public record AppelVue(TacheAppel tache, String producteur, String telephone, String agent) {}

    private final ServiceTransaction serviceTransaction;
    private final ServiceAppels serviceAppels;
    private final ServiceActeurs serviceActeurs;
    private final ServiceMarche serviceMarche;
    private final ActeurCourant acteurCourant;

    public ControleurRelais(ServiceTransaction serviceTransaction, ServiceAppels serviceAppels,
                            ServiceActeurs serviceActeurs, ServiceMarche serviceMarche,
                            ActeurCourant acteurCourant) {
        this.serviceTransaction = serviceTransaction;
        this.serviceAppels = serviceAppels;
        this.serviceActeurs = serviceActeurs;
        this.serviceMarche = serviceMarche;
        this.acteurCourant = acteurCourant;
    }

    @GetMapping
    public String accueil(Model modele) {
        List<Acteur> producteurs = serviceActeurs.tous().stream()
                .filter(acteur -> acteur.role() == Role.PRODUCTEUR)
                .sorted(Comparator.comparing(Acteur::nom))
                .toList();
        modele.addAttribute("appels", serviceAppels.aPasser().stream().map(this::vue).toList());
        modele.addAttribute("recents", serviceAppels.recentes().stream().map(this::vue).toList());
        modele.addAttribute("demandes", serviceMarche.besoinsOuverts());
        modele.addAttribute("producteurs", producteurs);
        modele.addAttribute("lieux", LieuConnu.values());
        modele.addAttribute("canaux", CanalContact.values());
        return "relais";
    }

    @PostMapping("/producteurs")
    public String creerProducteur(@RequestParam("nom") String nom,
                                  @RequestParam("telephone") String telephone,
                                  @RequestParam("zone") LieuConnu zone,
                                  @RequestParam("canal") CanalContact canal,
                                  RedirectAttributes attributs) {
        try {
            Acteur producteur = serviceActeurs.enregistrer(nom, telephone, Role.PRODUCTEUR, zone.libelle());
            serviceActeurs.changerCanal(producteur.id(), canal);
            attributs.addFlashAttribute("message", "Producteur enregistré : " + producteur.nom() + ".");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/relais";
    }

    @PostMapping("/producteurs/{id}/canal")
    public String changerCanal(@PathVariable("id") UUID id, @RequestParam("canal") CanalContact canal,
                               RedirectAttributes attributs) {
        try {
            exigerProducteurSansAccesWeb(id);
            Acteur producteur = serviceActeurs.changerCanal(id, canal);
            attributs.addFlashAttribute("message",
                    producteur.nom() + " sera désormais contacté par : " + canal.libelle().toLowerCase() + ".");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/relais";
    }

    @GetMapping("/producteurs/{id}/offre")
    public String formulaireOffre(@PathVariable("id") UUID id, Model modele) {
        Acteur producteur = exigerProducteurSansAccesWeb(id);
        modele.addAttribute("producteur", producteur);
        modele.addAttribute("filieres", Filiere.values());
        modele.addAttribute("contenants", Contenant.values());
        modele.addAttribute("contenantParDefaut", Contenant.SAC);
        modele.addAttribute("qualites", Qualite.values());
        return "relais-offre";
    }

    @PostMapping("/producteurs/{id}/offre")
    public String declarerOffre(@PathVariable("id") UUID id,
                                @RequestParam("filiere") Filiere filiere,
                                @RequestParam("quantite") BigDecimal quantite,
                                @RequestParam("contenant") Contenant contenant,
                                @RequestParam(value = "poidsContenant", required = false) BigDecimal poidsContenant,
                                @RequestParam("prix") BigDecimal prix,
                                @RequestParam("qualite") Qualite qualite,
                                RedirectAttributes attributs) {
        try {
            Offre offre = serviceTransaction.declarerOffreParRelais(id, filiere, quantite, contenant, poidsContenant,
                    prix, qualite);
            attributs.addFlashAttribute("message", "Offre publiée : " + Affichage.quantite(offre) + " de "
                    + offre.filiere().libelle() + ", " + Affichage.prixUnite(offre) + ". Les acheteurs la voient déjà.");
            return "redirect:/relais";
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/relais/producteurs/" + id + "/offre";
        }
    }

    @PostMapping("/appels/{id}/reponse")
    public String repondre(@PathVariable("id") UUID id,
                           @RequestParam("decision") String decision,
                           @RequestParam(value = "note", required = false) String note,
                           @RequestParam(value = "lu", required = false) boolean lu,
                           RedirectAttributes attributs) {
        try {
            String aDire = serviceTransaction.repondreParAgent(id, "ACCEPTEE".equals(decision),
                    acteurCourant.exiger().id(), note, lu);
            attributs.addFlashAttribute("message", "Réponse enregistrée. À dire au producteur : " + aDire);
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/relais";
    }

    @PostMapping("/appels/{id}/fait")
    public String appelFait(@PathVariable("id") UUID id,
                            @RequestParam(value = "note", required = false) String note,
                            RedirectAttributes attributs) {
        try {
            serviceTransaction.cloturerAppel(id, acteurCourant.exiger().id(), note);
            attributs.addFlashAttribute("message", "Appel noté comme passé.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/relais";
    }

    /**
     * L'agent relais agit pour les agriculteurs sans accès web. Un agriculteur qui a son accès web gère
     * lui-même ses offres et sa façon d'être contacté.
     */
    private Acteur exigerProducteurSansAccesWeb(UUID id) {
        Acteur producteur = serviceActeurs.parId(id);
        if (producteur.role() != Role.PRODUCTEUR) {
            throw new AccesRefuseException("cet acteur n'est pas un agriculteur");
        }
        if (producteur.peutSeConnecter()) {
            throw new AccesRefuseException("cet agriculteur utilise l'application, il gère lui-même ses offres");
        }
        return producteur;
    }

    private AppelVue vue(TacheAppel tache) {
        Acteur producteur = serviceActeurs.parId(tache.producteurId());
        String agent = tache.traiteePar() == null ? null : serviceActeurs.parId(tache.traiteePar()).nom();
        return new AppelVue(tache, producteur.nom(), producteur.telephone().format(), agent);
    }
}
