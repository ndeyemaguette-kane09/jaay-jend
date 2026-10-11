package sn.agricol.app.web;

import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.StatutCommande;

@Controller
public class ControleurAdmin {

    private final ServiceCommande serviceCommande;
    private final ServiceActeurs serviceActeurs;
    private final PresentationCommandes presentation;

    public ControleurAdmin(ServiceCommande serviceCommande, ServiceActeurs serviceActeurs,
                           PresentationCommandes presentation) {
        this.serviceCommande = serviceCommande;
        this.serviceActeurs = serviceActeurs;
        this.presentation = presentation;
    }

    @GetMapping("/admin")
    public String supervision(Model modele) {
        List<CommandeVue> toutes = presentation.vues(serviceCommande.toutes());
        modele.addAttribute("aRepartir", filtrer(toutes, StatutCommande.CONFIRMEE));
        modele.addAttribute("enTransport", filtrer(toutes, StatutCommande.TRANSPORT_AFFECTE));
        modele.addAttribute("litiges", filtrer(toutes, StatutCommande.CONTESTEE));
        modele.addAttribute("toutes", toutes);
        modele.addAttribute("nbComptes", serviceActeurs.tous().size());
        return "admin";
    }

    private static List<CommandeVue> filtrer(List<CommandeVue> vues, StatutCommande statut) {
        return vues.stream().filter(vue -> vue.commande().statut() == statut).toList();
    }
}
