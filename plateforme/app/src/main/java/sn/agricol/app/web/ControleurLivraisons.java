package sn.agricol.app.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sn.agricol.app.securite.AccesRefuseException;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.app.transaction.ServiceTransaction;
import sn.agricol.commande.Commande;
import sn.agricol.commande.ContenuPreuve;
import sn.agricol.commande.PreuveLivraison;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.StatutCommande;
import sn.agricol.commande.TypePreuve;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.domaine.Lieu;

@Controller
public class ControleurLivraisons {

    public record Detail(CommandeVue vue, String fenetre, String distance, String carteEnlevement,
                         String carteLivraison, String receptionnaire) {}

    private final ServiceTransaction serviceTransaction;
    private final ServiceCommande serviceCommande;
    private final ServiceMarche serviceMarche;
    private final PresentationCommandes presentation;
    private final ActeurCourant acteurCourant;

    public ControleurLivraisons(ServiceTransaction serviceTransaction, ServiceCommande serviceCommande,
                                ServiceMarche serviceMarche, PresentationCommandes presentation,
                                ActeurCourant acteurCourant) {
        this.serviceTransaction = serviceTransaction;
        this.serviceCommande = serviceCommande;
        this.serviceMarche = serviceMarche;
        this.presentation = presentation;
        this.acteurCourant = acteurCourant;
    }

    @GetMapping("/livraisons")
    public String liste(Model modele) {
        List<CommandeVue> aLivrer = new ArrayList<>();
        List<CommandeVue> livrees = new ArrayList<>();
        for (Commande commande : serviceCommande.commandesDuTransporteur(acteurCourant.exiger().id())) {
            if (commande.statut() == StatutCommande.TRANSPORT_AFFECTE) {
                aLivrer.add(presentation.vue(commande));
            } else {
                livrees.add(presentation.vue(commande));
            }
        }
        modele.addAttribute("aLivrer", aLivrer);
        modele.addAttribute("livrees", livrees);
        return "livraisons";
    }

    @GetMapping("/livraisons/{id}")
    public String detail(@PathVariable("id") UUID id, Model modele) {
        Commande commande = exigerAcces(id);
        Besoin besoin = serviceMarche.besoin(commande.besoinId());
        Offre offre = serviceMarche.offre(commande.offreId());
        Lieu depart = offre.lieuEnlevement();
        Lieu arrivee = besoin.lieuLivraison();
        List<PreuveLivraison> preuves = commande.livreeLe() == null
                ? List.of()
                : serviceCommande.preuvesDe(id);
        String receptionnaire = preuves.stream()
                .filter(p -> p.nature() == TypePreuve.SIGNATURE)
                .map(PreuveLivraison::libelle)
                .findFirst()
                .orElse(null);

        modele.addAttribute("detail", new Detail(presentation.vue(commande),
                "du " + besoin.debutFenetre() + " au " + besoin.finFenetre(),
                String.format(Locale.FRANCE, "environ %.0f km à vol d'oiseau", depart.distanceKm(arrivee)),
                carte(depart), carte(arrivee), receptionnaire));
        modele.addAttribute("preuves", preuves);
        return "livraison-detail";
    }

    @GetMapping("/livraisons/{id}/preuves/{preuveId}")
    public ResponseEntity<byte[]> preuve(@PathVariable("id") UUID id,
                                         @PathVariable("preuveId") UUID preuveId) {
        exigerAcces(id);
        ContenuPreuve contenu = serviceCommande.contenuPreuve(id, preuveId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contenu.typeMime()))
                .body(contenu.octets());
    }

    @PostMapping("/livraisons/{id}/livrer")
    public String livrer(@PathVariable("id") UUID id,
                         @RequestParam(name = "photos", required = false) List<MultipartFile> photos,
                         @RequestParam("signature") String signature,
                         @RequestParam("receptionnaire") String receptionnaire,
                         RedirectAttributes attributs) throws IOException {
        exigerAcces(id);
        try {
            serviceTransaction.declarerLivraison(id, acteurCourant.exiger().id(),
                    AssemblagePreuves.assembler(photos, signature, receptionnaire));
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("messageErreur", e.getMessage());
        }
        return "redirect:/livraisons/" + id;
    }

    /**
     * Envoi différé depuis le téléphone du transporteur, revenu dans une zone couverte. Il reçoit un code
     * HTTP au lieu d'une page : 204 si la livraison est enregistrée, 409 avec le motif sinon.
     */
    @PostMapping(value = "/livraisons/{id}/livrer", headers = "X-Envoi-Differe")
    public ResponseEntity<String> livrerEnDiffere(@PathVariable("id") UUID id,
                                                  @RequestParam(name = "photos", required = false) List<MultipartFile> photos,
                                                  @RequestParam("signature") String signature,
                                                  @RequestParam("receptionnaire") String receptionnaire)
            throws IOException {
        Commande commande = exigerAcces(id);
        if (commande.livreeLe() != null) {
            return ResponseEntity.noContent().build();
        }
        try {
            serviceTransaction.declarerLivraison(id, acteurCourant.exiger().id(),
                    AssemblagePreuves.assembler(photos, signature, receptionnaire));
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.status(409).contentType(MediaType.TEXT_PLAIN).body(e.getMessage());
        }
    }

    private Commande exigerAcces(UUID commandeId) {
        Commande commande = serviceCommande.parId(commandeId);
        if (!acteurCourant.exiger().id().equals(commande.transporteurId())) {
            throw new AccesRefuseException("cette livraison ne t'est pas confiée");
        }
        return commande;
    }

    private static String carte(Lieu lieu) {
        String latitude = String.format(Locale.ROOT, "%.5f", lieu.latitude());
        String longitude = String.format(Locale.ROOT, "%.5f", lieu.longitude());
        return "https://www.openstreetmap.org/?mlat=" + latitude + "&mlon=" + longitude
                + "#map=14/" + latitude + "/" + longitude;
    }
}
