package sn.agricol.app.web;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sn.agricol.app.securite.AccesRefuseException;
import sn.agricol.app.securite.ActeurAuthentifie;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.commande.Commande;
import sn.agricol.commande.PreuveLivraison;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.TypePreuve;

@Controller
public class ControleurBonLivraison {

    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter
            .ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE).withZone(ZoneId.of("Africa/Dakar"));

    private final ServiceCommande serviceCommande;
    private final PresentationCommandes presentation;
    private final ActeurCourant acteurCourant;

    public ControleurBonLivraison(ServiceCommande serviceCommande, PresentationCommandes presentation,
                                  ActeurCourant acteurCourant) {
        this.serviceCommande = serviceCommande;
        this.presentation = presentation;
        this.acteurCourant = acteurCourant;
    }

    /**
     * Le bon est visible par les parties de la commande et par l'admin. Les prix restent entre l'acheteur
     * et l'agriculteur : le transporteur ne les voit pas, l'admin seulement en cas de contestation.
     */
    @GetMapping("/bons/{id}")
    public String bon(@PathVariable("id") UUID id, Model modele) {
        Commande commande = serviceCommande.parId(id);
        ActeurAuthentifie connecte = acteurCourant.exiger();
        boolean partie = connecte.id().equals(commande.acheteurId()) || connecte.id().equals(commande.producteurId());
        boolean transporteur = connecte.id().equals(commande.transporteurId());
        if (!partie && !transporteur && !connecte.estAdmin()) {
            throw new AccesRefuseException("ce bon de livraison n'est pas à toi");
        }
        boolean avecPrix = partie || (connecte.estAdmin() && commande.motifContestation() != null);
        String receptionnaire = commande.livreeLe() == null ? null : serviceCommande.preuvesDe(id).stream()
                .filter(p -> p.nature() == TypePreuve.SIGNATURE)
                .map(PreuveLivraison::libelle)
                .findFirst()
                .orElse(null);
        modele.addAttribute("vue", presentation.vue(commande));
        modele.addAttribute("commande", commande);
        modele.addAttribute("avecPrix", avecPrix);
        modele.addAttribute("confirmeeLe", commande.confirmeeLe() == null ? "" : DATE_HEURE.format(commande.confirmeeLe()));
        modele.addAttribute("constateeLe", commande.constateeLe() == null ? "" : DATE_HEURE.format(commande.constateeLe()));
        modele.addAttribute("receptionnaire", receptionnaire);
        modele.addAttribute("retour", retourPour(connecte, commande));
        return "bon-livraison";
    }

    private static String retourPour(ActeurAuthentifie connecte, Commande commande) {
        if (connecte.id().equals(commande.transporteurId())) return "/livraisons/" + commande.id();
        if (connecte.id().equals(commande.producteurId())) return "/agriculteur/commandes";
        return "/commandes/" + commande.id();
    }
}
