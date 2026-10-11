package sn.agricol.app.web;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.inscription.ServiceInscriptions;

@Controller
@RequestMapping("/admin/inscriptions")
public class ControleurInscriptionsAdmin {

    public record InscriptionVue(Acteur acteur, String depuis) {}

    private static final DateTimeFormatter DATE = DateTimeFormatter
            .ofPattern("'inscrit le' d MMM 'à' HH:mm", Locale.FRANCE).withZone(ZoneId.of("Africa/Dakar"));

    private final ServiceActeurs serviceActeurs;
    private final ServiceInscriptions serviceInscriptions;

    public ControleurInscriptionsAdmin(ServiceActeurs serviceActeurs, ServiceInscriptions serviceInscriptions) {
        this.serviceActeurs = serviceActeurs;
        this.serviceInscriptions = serviceInscriptions;
    }

    @GetMapping
    public String liste(Model modele) {
        modele.addAttribute("demandes", serviceActeurs.inscriptionsEnAttente().stream()
                .map(a -> new InscriptionVue(a, DATE.format(a.creeLe())))
                .toList());
        return "admin-inscriptions";
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable("id") UUID id, RedirectAttributes attributs) {
        try {
            Acteur acteur = serviceInscriptions.valider(id);
            attributs.addFlashAttribute("message", "Compte de " + acteur.nom()
                    + " activé. Un SMS de bienvenue lui est parti.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/inscriptions";
    }

    @PostMapping("/{id}/refuser")
    public String refuser(@PathVariable("id") UUID id, RedirectAttributes attributs) {
        try {
            Acteur acteur = serviceInscriptions.refuser(id);
            attributs.addFlashAttribute("message", "Inscription de " + acteur.nom() + " refusée. Il en est prévenu par SMS.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/inscriptions";
    }
}
