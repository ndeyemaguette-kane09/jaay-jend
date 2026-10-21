package sn.agricol.app.prix;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.agricol.commande.Commande;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.StatutCommande;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.domaine.ReleveDesPrix;
import sn.agricol.marche.domaine.ReleveDesPrix.PrixProduit;
import sn.agricol.marche.domaine.ReleveDesPrix.Vente;
import sn.agricol.shared.Filiere;

@Service
public class ServicePrix {

    private final ServiceMarche serviceMarche;
    private final ServiceCommande serviceCommande;

    public ServicePrix(ServiceMarche serviceMarche, ServiceCommande serviceCommande) {
        this.serviceMarche = serviceMarche;
        this.serviceCommande = serviceCommande;
    }

    @Transactional(readOnly = true)
    public List<PrixProduit> duJour() {
        Instant depuis = Instant.now().minus(Duration.ofDays(ReleveDesPrix.JOURS_DE_VENTES));
        Map<UUID, Filiere> filiereDuBesoin = new HashMap<>();
        List<Vente> ventes = new ArrayList<>();
        for (Commande commande : serviceCommande.toutes()) {
            if (commande.confirmeeLe() == null || commande.confirmeeLe().isBefore(depuis)) {
                continue;
            }
            if (commande.statut() == StatutCommande.ANNULEE) {
                continue;
            }
            Filiere filiere = filiereDuBesoin.computeIfAbsent(commande.besoinId(),
                    id -> serviceMarche.besoin(id).filiere());
            ventes.add(new Vente(filiere, commande.prixParKg().valeur(), commande.quantite().valeur()));
        }
        Map<Filiere, List<BigDecimal>> offres = new EnumMap<>(Filiere.class);
        for (Offre offre : serviceMarche.offresDisponibles()) {
            offres.computeIfAbsent(offre.filiere(), f -> new ArrayList<>()).add(offre.prixDemandeParKg().valeur());
        }
        return ReleveDesPrix.calculer(ventes, offres);
    }

    @Transactional(readOnly = true)
    public Optional<PrixProduit> duJour(Filiere filiere) {
        return duJour().stream().filter(p -> p.filiere() == filiere).findFirst();
    }
}
