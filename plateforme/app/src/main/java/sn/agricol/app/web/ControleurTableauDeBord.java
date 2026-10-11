package sn.agricol.app.web;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import sn.agricol.acteurs.Role;
import sn.agricol.app.securite.ActeurAuthentifie;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.commande.Proposition;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.StatutCommande;
import sn.agricol.commande.StatutProposition;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.ServiceMarche;

@Controller
public class ControleurTableauDeBord {

    public record BesoinVue(Besoin besoin, String etat) {}

    private final ServiceMarche serviceMarche;
    private final ServiceCommande serviceCommande;
    private final PresentationCommandes presentation;
    private final ActeurCourant acteurCourant;

    public ControleurTableauDeBord(ServiceMarche serviceMarche, ServiceCommande serviceCommande,
                                   PresentationCommandes presentation, ActeurCourant acteurCourant) {
        this.serviceMarche = serviceMarche;
        this.serviceCommande = serviceCommande;
        this.presentation = presentation;
        this.acteurCourant = acteurCourant;
    }

    @GetMapping("/")
    public String tableauDeBord(Model modele) {
        ActeurAuthentifie connecte = acteurCourant.exiger();
        if (connecte.role() == Role.TRANSPORTEUR) {
            return "redirect:/livraisons";
        }
        if (connecte.role() == Role.RELAIS) {
            return "redirect:/relais";
        }
        if (connecte.estAdmin()) {
            return "redirect:/admin";
        }
        if (connecte.role() == Role.PRODUCTEUR) {
            return "redirect:/agriculteur";
        }

        List<BesoinVue> besoins = serviceMarche.besoinsOuvertsDe(connecte.id()).stream()
                .map(this::vue)
                .toList();
        List<CommandeVue> enCours = presentation.vues(serviceCommande.commandesDe(connecte.id()).stream()
                .filter(c -> c.statut() != StatutCommande.SOLDEE && c.statut() != StatutCommande.ANNULEE)
                .toList());

        modele.addAttribute("besoins", besoins);
        modele.addAttribute("commandesEnCours", enCours);
        modele.addAttribute("offres", serviceMarche.offresDisponibles());
        modele.addAttribute("debutant", besoins.isEmpty() && enCours.isEmpty());
        return "tableau-de-bord";
    }

    private BesoinVue vue(Besoin besoin) {
        List<Proposition> propositions = serviceCommande.propositionsDuBesoin(besoin.id());
        long enAttente = propositions.stream()
                .filter(p -> p.statut() == StatutProposition.ENVOYEE)
                .count();
        String etat;
        if (enAttente > 0) {
            etat = "En attente de réponse du producteur";
        } else if (propositions.isEmpty()) {
            etat = "Aucune proposition envoyée pour l'instant";
        } else {
            etat = "Dernière proposition : " + propositions.get(0).statut().libelle().toLowerCase(Locale.FRANCE);
        }
        return new BesoinVue(besoin, etat);
    }
}
