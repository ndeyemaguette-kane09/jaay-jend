package sn.agricol.app.web;

import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sn.agricol.acteurs.Role;
import sn.agricol.app.inscription.ServiceInscriptions;
import sn.agricol.marche.domaine.LieuConnu;

@Controller
@RequestMapping("/inscription")
public class ControleurInscription {

    public record ChoixMetier(Role role, String titre, String detail) {}

    private static final List<ChoixMetier> METIERS = List.of(
            new ChoixMetier(Role.PRODUCTEUR, "Je cultive", "Je vends mes récoltes"),
            new ChoixMetier(Role.ACHETEUR, "J'achète pour revendre", "Grossiste, marché, restaurant, boutique"),
            new ChoixMetier(Role.TRANSPORTEUR, "Je transporte", "Camion, pick-up, charrette"));

    private final ServiceInscriptions serviceInscriptions;

    public ControleurInscription(ServiceInscriptions serviceInscriptions) {
        this.serviceInscriptions = serviceInscriptions;
    }

    @GetMapping
    public String formulaire(Model modele) {
        garnir(modele, Role.PRODUCTEUR, "", "", null);
        return "inscription";
    }

    @PostMapping
    public String inscrire(@RequestParam("role") Role role,
                           @RequestParam("nom") String nom,
                           @RequestParam("telephone") String telephone,
                           @RequestParam("zone") LieuConnu zone,
                           @RequestParam("motDePasse") String motDePasse,
                           @RequestParam("confirmation") String confirmation,
                           Model modele) {
        try {
            serviceInscriptions.inscrire(nom, telephone, role, zone, motDePasse, confirmation);
            return "redirect:/connexion?inscrit";
        } catch (IllegalArgumentException | IllegalStateException e) {
            modele.addAttribute("erreur", messagePour(e));
            garnir(modele, role, nom, telephone, zone);
            return "inscription";
        }
    }

    private static String messagePour(RuntimeException e) {
        String message = e.getMessage();
        if (message != null && message.startsWith("numero deja enregistre")) {
            return "Ce numéro a déjà un compte. Connecte-toi, ou contacte l'équipe si tu as oublié ton mot de passe.";
        }
        if (message == null || message.isBlank()) {
            return "Ta demande n'a pas pu être enregistrée.";
        }
        return Character.toUpperCase(message.charAt(0)) + message.substring(1) + ".";
    }

    private static void garnir(Model modele, Role role, String nom, String telephone, LieuConnu zone) {
        modele.addAttribute("metiers", METIERS);
        modele.addAttribute("roleChoisi", role);
        modele.addAttribute("nom", nom);
        modele.addAttribute("telephone", telephone);
        modele.addAttribute("zoneChoisie", zone);
        modele.addAttribute("lieux", LieuConnu.values());
        modele.addAttribute("longueurMinimale", ServiceInscriptions.LONGUEUR_MINIMALE_MOT_DE_PASSE);
    }
}
