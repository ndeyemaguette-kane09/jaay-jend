package sn.agricol.app.web;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sn.agricol.app.photos.StockagePhotos;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.ProfilTransporteur;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.commande.Commande;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.StatutCommande;
import sn.agricol.marche.domaine.LieuConnu;

@Controller
public class ControleurProfil {

    private static final ZoneId DAKAR = ZoneId.of("Africa/Dakar");

    public record Chiffre(String libelle, long valeur) {}

    private final ServiceActeurs serviceActeurs;
    private final ServiceCommande serviceCommande;
    private final ActeurCourant acteurCourant;
    private final PasswordEncoder encodeur;
    private final StockagePhotos stockagePhotos;

    public ControleurProfil(ServiceActeurs serviceActeurs, ServiceCommande serviceCommande,
                            ActeurCourant acteurCourant, PasswordEncoder encodeur, StockagePhotos stockagePhotos) {
        this.stockagePhotos = stockagePhotos;
        this.serviceActeurs = serviceActeurs;
        this.serviceCommande = serviceCommande;
        this.acteurCourant = acteurCourant;
        this.encodeur = encodeur;
    }

    @PostMapping("/profil/photo")
    public String changerPhoto(@RequestParam("photo") MultipartFile photo, RedirectAttributes attributs) {
        try {
            if (!StockagePhotos.fournie(photo)) {
                throw new IllegalArgumentException("choisis une photo");
            }
            UUID id = acteurCourant.exiger().id();
            serviceActeurs.changerPhoto(id, stockagePhotos.enregistrerPortrait(id, photo));
            attributs.addFlashAttribute("message", "Ta photo est enregistrée.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/profil";
    }

    @GetMapping("/profil")
    public String afficher(Model modele) {
        Acteur acteur = serviceActeurs.parId(acteurCourant.exiger().id());
        modele.addAttribute("acteur", acteur);
        modele.addAttribute("lieux", LieuConnu.values());
        modele.addAttribute("chiffres", chiffres(acteur));
        if (acteur.role() == Role.TRANSPORTEUR) {
            ProfilTransporteur profil = serviceActeurs.profilTransporteur(acteur.id());
            modele.addAttribute("profil", profil);
            modele.addAttribute("zonesChoisies", profil.zonesListe());
        }
        return "profil";
    }

    @PostMapping("/profil")
    public String identite(@RequestParam("nom") String nom, @RequestParam("zone") LieuConnu zone,
                           RedirectAttributes attributs) {
        try {
            serviceActeurs.mettreAJourIdentite(acteurCourant.exiger().id(), nom, zone.libelle());
            attributs.addFlashAttribute("message", "Tes informations sont enregistrées.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/profil";
    }

    @PostMapping("/profil/transporteur")
    public String transporteur(@RequestParam("vehicule") String vehicule,
                               @RequestParam(value = "capacite", required = false) Integer capacite,
                               @RequestParam(value = "zones", required = false) List<String> zones,
                               @RequestParam(value = "disponible", required = false) boolean disponible,
                               RedirectAttributes attributs) {
        try {
            Set<String> valides = Arrays.stream(LieuConnu.values()).map(LieuConnu::libelle)
                    .collect(Collectors.toSet());
            List<String> retenues = zones == null
                    ? List.of()
                    : zones.stream().filter(valides::contains).distinct().toList();
            serviceActeurs.mettreAJourProfilTransporteur(acteurCourant.exiger().id(), vehicule, capacite,
                    retenues, disponible);
            attributs.addFlashAttribute("message", disponible
                    ? "Profil enregistré. Tu peux recevoir des livraisons."
                    : "Profil enregistré. Tu es indisponible : on ne te proposera pas de livraison.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/profil";
    }

    @PostMapping("/profil/mot-de-passe")
    public String motDePasse(@RequestParam("ancien") String ancien, @RequestParam("nouveau") String nouveau,
                             @RequestParam("confirmation") String confirmation,
                             RedirectAttributes attributs) {
        UUID id = acteurCourant.exiger().id();
        Acteur acteur = serviceActeurs.parId(id);
        if (!encodeur.matches(ancien, acteur.motDePasse())) {
            attributs.addFlashAttribute("erreur", "Le mot de passe actuel est incorrect.");
        } else if (nouveau.length() < 8) {
            attributs.addFlashAttribute("erreur", "Le nouveau mot de passe doit avoir au moins 8 caractères.");
        } else if (!nouveau.equals(confirmation)) {
            attributs.addFlashAttribute("erreur", "La confirmation ne correspond pas au nouveau mot de passe.");
        } else {
            serviceActeurs.ouvrirAccesWeb(id, encodeur.encode(nouveau));
            attributs.addFlashAttribute("message", "Ton mot de passe est changé.");
        }
        return "redirect:/profil";
    }

    private List<Chiffre> chiffres(Acteur acteur) {
        List<Chiffre> chiffres = new ArrayList<>();
        if (acteur.role() == Role.ACHETEUR) {
            List<Commande> commandes = serviceCommande.commandesDe(acteur.id());
            chiffres.add(new Chiffre("Commandes en cours", commandes.stream()
                    .filter(c -> c.statut() != StatutCommande.SOLDEE && c.statut() != StatutCommande.ANNULEE)
                    .count()));
            chiffres.add(new Chiffre("Commandes terminées", commandes.stream()
                    .filter(c -> c.statut() == StatutCommande.SOLDEE).count()));
        }
        if (acteur.role() == Role.TRANSPORTEUR) {
            List<Commande> commandes = serviceCommande.commandesDuTransporteur(acteur.id());
            YearMonth moisCourant = YearMonth.now(DAKAR);
            chiffres.add(new Chiffre("Livraisons à faire", commandes.stream()
                    .filter(c -> c.statut() == StatutCommande.TRANSPORT_AFFECTE).count()));
            chiffres.add(new Chiffre("Livraisons effectuées", commandes.stream()
                    .filter(c -> c.livreeLe() != null).count()));
            chiffres.add(new Chiffre("Livrées ce mois-ci", commandes.stream()
                    .filter(c -> c.livreeLe() != null
                            && YearMonth.from(c.livreeLe().atZone(DAKAR)).equals(moisCourant))
                    .count()));
        }
        return chiffres;
    }
}
