package sn.agricol.app.web;

import java.util.List;
import org.springframework.stereotype.Component;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.commande.Commande;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;

@Component
public class PresentationCommandes {

    private final ServiceMarche serviceMarche;
    private final ServiceActeurs serviceActeurs;

    public PresentationCommandes(ServiceMarche serviceMarche, ServiceActeurs serviceActeurs) {
        this.serviceMarche = serviceMarche;
        this.serviceActeurs = serviceActeurs;
    }

    public CommandeVue vue(Commande commande) {
        Besoin besoin = serviceMarche.besoin(commande.besoinId());
        Offre offre = serviceMarche.offre(commande.offreId());
        Acteur producteur = serviceActeurs.parId(commande.producteurId());
        Acteur acheteur = serviceActeurs.parId(commande.acheteurId());
        String transporteur = commande.transporteurId() == null
                ? null
                : serviceActeurs.parId(commande.transporteurId()).nom();
        return new CommandeVue(commande, besoin.filiere().libelle(), besoin.lieuLivraison().nom(),
                offre.lieuEnlevement().nom(), producteur.nom(), producteur.telephone().format(),
                acheteur.nom(), acheteur.telephone().format(), transporteur,
                besoin.debutFenetre().toString(), besoin.finFenetre().toString());
    }

    public List<CommandeVue> vues(List<Commande> commandes) {
        return commandes.stream().map(this::vue).toList();
    }
}
