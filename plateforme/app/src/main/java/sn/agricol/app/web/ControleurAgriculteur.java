package sn.agricol.app.web;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.photos.StockagePhotos;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.app.transaction.ServiceTransaction;
import sn.agricol.commande.Commande;
import sn.agricol.commande.Proposition;
import sn.agricol.commande.ServiceCommande;
import sn.agricol.commande.StatutCommande;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.Offre;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.StatutBesoin;
import sn.agricol.marche.StatutOffre;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Qualite;
import sn.agricol.shared.Contenant;

@Controller
@RequestMapping("/agriculteur")
public class ControleurAgriculteur {

    public record PropositionVue(String code, String acheteur, String quoi, String image, String prixParKg,
                                 String montant, String lieuLivraison, String fenetre, String depuis) {}

    public record OffreVue(Offre offre, String produit, String filiere, String image, String quantite,
                           String prix, String etat, boolean reservee, long demandesOuvertes,
                           String pourAcheteur, boolean reponseRefusee) {}

    public record PrixDuJour(String produit, String filiere, String prixMoyen, int nombreOffres) {}

    public record DemandeVue(Besoin besoin, String produit, String filiere, String image, String quoi,
                             String quantite, String prixVise, String prixUnite, String lieu, String fenetre,
                             String acheteur, Long distanceKm, boolean dejaRepondu) {}

    public record CommandeAgriculteurVue(CommandeVue vue, String montant, boolean enCours) {}

    private static final ZoneId DAKAR = ZoneId.of("Africa/Dakar");
    private static final int HORIZON_JOURS = 90;

    private final ServiceMarche serviceMarche;
    private final ServiceCommande serviceCommande;
    private final ServiceActeurs serviceActeurs;
    private final ServiceTransaction serviceTransaction;
    private final PresentationCommandes presentation;
    private final StockagePhotos stockagePhotos;
    private final ImagesProduits images;
    private final ActeurCourant acteurCourant;

    public ControleurAgriculteur(ServiceMarche serviceMarche, ServiceCommande serviceCommande,
                                 ServiceActeurs serviceActeurs, ServiceTransaction serviceTransaction,
                                 PresentationCommandes presentation, StockagePhotos stockagePhotos,
                                 ImagesProduits images, ActeurCourant acteurCourant) {
        this.images = images;
        this.serviceMarche = serviceMarche;
        this.serviceCommande = serviceCommande;
        this.serviceActeurs = serviceActeurs;
        this.serviceTransaction = serviceTransaction;
        this.presentation = presentation;
        this.stockagePhotos = stockagePhotos;
        this.acteurCourant = acteurCourant;
    }

    @GetMapping
    public String accueil(Model modele) {
        Acteur moi = moi();
        List<Besoin> demandesOuvertes = serviceMarche.besoinsOuverts();
        List<Commande> commandes = serviceCommande.commandesDuProducteur(moi.id());

        List<OffreVue> offres = serviceMarche.offresDe(moi.id()).stream()
                .filter(o -> o.statut() == StatutOffre.DISPONIBLE || o.statut() == StatutOffre.RESERVEE)
                .map(o -> vueOffre(o, demandesOuvertes))
                .toList();

        YearMonth ceMois = YearMonth.now(DAKAR);
        Fcfa gagne = commandes.stream()
                .filter(c -> c.statut() == StatutCommande.SOLDEE && c.soldeeLe() != null
                        && YearMonth.from(c.soldeeLe().atZone(DAKAR)).equals(ceMois))
                .map(Commande::montantDu)
                .reduce(Fcfa.ZERO, Fcfa::plus);
        long enCours = commandes.stream().filter(c -> estEnCours(c.statut())).count();

        modele.addAttribute("prenom", Affichage.prenom(moi.nom()));
        modele.addAttribute("aujourdhui", Affichage.jour(LocalDate.now(DAKAR)));
        modele.addAttribute("zone", moi.zone());
        modele.addAttribute("propositions", serviceCommande.propositionsEnAttenteDuProducteur(moi.id()).stream()
                .map(this::vueProposition).toList());
        modele.addAttribute("prixDuJour", prixDuJour());
        modele.addAttribute("offres", offres);
        modele.addAttribute("demandesOuvertes", demandesOuvertes.size());
        modele.addAttribute("quelquesDemandes", demandesOuvertes.stream().limit(3).map(b -> vueDemande(b, moi)).toList());
        modele.addAttribute("gagneCeMois", Affichage.fcfa(gagne));
        modele.addAttribute("commandesEnCours", enCours);
        modele.addAttribute("fiabilite", moi.indiceFiabilite());
        modele.addAttribute("debutant", offres.isEmpty() && commandes.isEmpty());
        return "agriculteur/accueil";
    }

    @PostMapping("/propositions/{code}/reponse")
    public String repondre(@PathVariable("code") String code, @RequestParam("decision") String decision,
                           RedirectAttributes attributs) {
        try {
            String retour = serviceTransaction.repondreParSms(code, "ACCEPTEE".equals(decision), moi().id());
            attributs.addFlashAttribute("message", retour);
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/agriculteur";
    }

    @GetMapping("/vendre")
    public String formulaireVente(@RequestParam(value = "filiere", required = false) Filiere filiere,
                                  Model modele) {
        modele.addAttribute("zone", moi().zone());
        modele.addAttribute("filiereChoisie", filiere == null ? Filiere.OIGNON : filiere);
        modele.addAttribute("filieres", Filiere.values());
        modele.addAttribute("contenantParDefaut", Contenant.SAC);
        garnirFormulaire(modele, LocalDate.now(DAKAR));
        return "agriculteur/vendre";
    }

    @PostMapping("/vendre")
    public String vendre(@RequestParam("filiere") Filiere filiere,
                         @RequestParam("quantite") BigDecimal quantite,
                         @RequestParam("contenant") Contenant contenant,
                         @RequestParam(value = "poidsContenant", required = false) BigDecimal poidsContenant,
                         @RequestParam("prix") BigDecimal prix,
                         @RequestParam("qualite") Qualite qualite,
                         @RequestParam(value = "disponibleLe", required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate disponibleLe,
                         @RequestParam(value = "photo", required = false) MultipartFile photo,
                         RedirectAttributes attributs) {
        try {
            stockagePhotos.verifier(photo);
            Offre offre = serviceTransaction.declarerOffreParProducteur(moi().id(), filiere, quantite, contenant,
                    poidsContenant, prix, qualite, disponibleLe);
            joindrePhoto(offre, photo);
            boolean annoncee = offre.disponibleLe().isAfter(LocalDate.now(DAKAR));
            String quoi = Affichage.quantite(offre) + " de " + offre.filiere().libelle();
            attributs.addFlashAttribute("message", annoncee
                    ? "C'est noté : " + quoi + " prêt le " + Affichage.dateCourte(offre.disponibleLe())
                            + ". Les acheteurs peuvent déjà réserver."
                    : "C'est publié : " + quoi + ", " + Affichage.prixUnite(offre) + ". Les acheteurs le voient déjà.");
            return "redirect:/agriculteur";
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/agriculteur/vendre?filiere=" + filiere.name();
        }
    }

    @GetMapping("/demandes")
    public String demandes(@RequestParam(value = "filiere", required = false) Filiere filiere, Model modele) {
        Acteur moi = moi();
        List<DemandeVue> demandes = serviceMarche.besoinsOuverts().stream()
                .filter(b -> filiere == null || b.filiere() == filiere)
                .map(b -> vueDemande(b, moi))
                .toList();
        modele.addAttribute("demandes", demandes);
        modele.addAttribute("filiereChoisie", filiere);
        modele.addAttribute("filieres", Filiere.values());
        return "agriculteur/demandes";
    }

    @GetMapping("/demandes/{id}")
    public String demande(@PathVariable("id") UUID id, Model modele) {
        Acteur moi = moi();
        Besoin besoin = serviceMarche.besoin(id);
        Optional<OffreVue> maReponse = serviceMarche.reponsesDuProducteurAuBesoin(moi.id(), id).stream()
                .filter(o -> o.statut() == StatutOffre.DISPONIBLE || o.statut() == StatutOffre.RESERVEE)
                .findFirst()
                .map(o -> vueOffre(o, List.of()));
        boolean parContenant = Affichage.parContenant(besoin.contenant());
        BigDecimal poids = parContenant ? besoin.poidsContenantKg() : BigDecimal.ONE;
        LocalDate aujourdHui = LocalDate.now(DAKAR);
        LocalDate dateProposee = besoin.debutFenetre().isAfter(aujourdHui) ? besoin.debutFenetre() : aujourdHui;

        modele.addAttribute("demande", vueDemande(besoin, moi));
        modele.addAttribute("ouverte", besoin.statut() == StatutBesoin.OUVERT);
        modele.addAttribute("maReponse", maReponse.filter(r -> !r.reponseRefusee()).orElse(null));
        modele.addAttribute("reponseRefusee", maReponse.map(OffreVue::reponseRefusee).orElse(false));
        modele.addAttribute("contenantPropose", parContenant ? besoin.contenant() : Contenant.KG);
        modele.addAttribute("poidsPropose", parContenant ? poids.stripTrailingZeros().toPlainString() : "");
        modele.addAttribute("quantiteProposee", besoin.quantite().valeur().divide(poids, 0, RoundingMode.CEILING));
        modele.addAttribute("prixPropose", besoin.prixCibleParKg().multiplie(poids).valeur());
        garnirFormulaire(modele, dateProposee);
        return "agriculteur/demande";
    }

    @PostMapping("/demandes/{id}/reponse")
    public String repondreADemande(@PathVariable("id") UUID id,
                                   @RequestParam("quantite") BigDecimal quantite,
                                   @RequestParam("contenant") Contenant contenant,
                                   @RequestParam(value = "poidsContenant", required = false) BigDecimal poidsContenant,
                                   @RequestParam("prix") BigDecimal prix,
                                   @RequestParam("qualite") Qualite qualite,
                                   @RequestParam(value = "disponibleLe", required = false)
                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate disponibleLe,
                                   @RequestParam(value = "photo", required = false) MultipartFile photo,
                                   RedirectAttributes attributs) {
        try {
            stockagePhotos.verifier(photo);
            Offre offre = serviceTransaction.repondreADemande(moi().id(), id, quantite, contenant, poidsContenant,
                    prix, qualite, disponibleLe);
            joindrePhoto(offre, photo);
            String acheteur = serviceActeurs.parId(serviceMarche.besoin(id).acheteurId()).nom();
            attributs.addFlashAttribute("message", "Ta réponse est partie chez " + acheteur
                    + ". Dès qu'il accepte, la commande est confirmée et tu es prévenu.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributs.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/agriculteur/demandes/" + id;
    }

    @GetMapping("/commandes")
    public String commandes(Model modele) {
        List<CommandeAgriculteurVue> vues = presentation.vues(serviceCommande.commandesDuProducteur(moi().id()))
                .stream()
                .map(v -> new CommandeAgriculteurVue(v,
                        Affichage.fcfa(v.commande().montantDu() != null ? v.commande().montantDu()
                                : v.commande().montantInitial()),
                        estEnCours(v.commande().statut())))
                .toList();
        modele.addAttribute("enCours", vues.stream().filter(CommandeAgriculteurVue::enCours).toList());
        modele.addAttribute("terminees", vues.stream().filter(v -> !v.enCours()).toList());
        return "agriculteur/commandes";
    }

    private Acteur moi() {
        return serviceActeurs.parId(acteurCourant.exiger().id());
    }

    private void joindrePhoto(Offre offre, MultipartFile photo) {
        if (StockagePhotos.fournie(photo)) {
            serviceMarche.attacherPhoto(offre.id(), stockagePhotos.enregistrer(offre.id(), photo));
        }
    }

    private void garnirFormulaire(Model modele, LocalDate dateProposee) {
        LocalDate aujourdHui = LocalDate.now(DAKAR);
        modele.addAttribute("contenants", Contenant.values());
        modele.addAttribute("qualites", Qualite.values());
        modele.addAttribute("aujourdhui", aujourdHui);
        modele.addAttribute("dateProposee", dateProposee);
        modele.addAttribute("dateMax", aujourdHui.plusDays(HORIZON_JOURS));
    }

    private static boolean estEnCours(StatutCommande statut) {
        return statut != StatutCommande.SOLDEE && statut != StatutCommande.ANNULEE;
    }

    private PropositionVue vueProposition(Proposition p) {
        Besoin besoin = serviceMarche.besoin(p.besoinId());
        Acteur acheteur = serviceActeurs.parId(p.acheteurId());
        Offre offre = serviceMarche.offre(p.offreId());
        return new PropositionVue(p.code(), acheteur.nom(),
                Affichage.quantite(p.quantite(), offre.contenant(), offre.poidsContenantKg()) + " de "
                        + besoin.filiere().libelle(),
                images.offre(offre), Affichage.fcfa(p.prixParKg()), Affichage.fcfa(p.montant()),
                besoin.lieuLivraison().nom(),
                "du " + Affichage.dateCourte(besoin.debutFenetre()) + " au " + Affichage.dateCourte(besoin.finFenetre()),
                depuis(p.envoyeeLe()));
    }

    private DemandeVue vueDemande(Besoin besoin, Acteur moi) {
        Long distance = LieuConnu.chercher(moi.zone())
                .map(zone -> Math.round(zone.lieu().distanceKm(besoin.lieuLivraison())))
                .orElse(null);
        boolean dejaRepondu = serviceMarche.reponsesDuProducteurAuBesoin(moi.id(), besoin.id()).stream()
                .anyMatch(o -> o.reponseEnAttente() || o.statut() == StatutOffre.RESERVEE);
        return new DemandeVue(besoin, besoin.filiere().libelle(), besoin.filiere().name().toLowerCase(),
                images.produit(besoin.filiere()), Affichage.quantite(besoin) + " de " + besoin.filiere().libelle(),
                Affichage.quantite(besoin), Affichage.fcfa(besoin.prixCibleParKg()), Affichage.prixUnite(besoin),
                besoin.lieuLivraison().nom(),
                "du " + Affichage.dateCourte(besoin.debutFenetre()) + " au " + Affichage.dateCourte(besoin.finFenetre()),
                serviceActeurs.parId(besoin.acheteurId()).nom(), distance, dejaRepondu);
    }

    private OffreVue vueOffre(Offre offre, List<Besoin> demandesOuvertes) {
        boolean reservee = offre.statut() == StatutOffre.RESERVEE;
        boolean annoncee = offre.disponibleLe().isAfter(LocalDate.now(DAKAR));
        String etat = reservee ? "Réservée par un acheteur"
                : annoncee ? "Prête le " + Affichage.dateCourte(offre.disponibleLe()) : "Disponible maintenant";
        long demandes = demandesOuvertes.stream().filter(b -> b.filiere() == offre.filiere()).count();
        String pourAcheteur = offre.besoinId() == null || offre.reponseRefusee() ? null
                : serviceActeurs.parId(serviceMarche.besoin(offre.besoinId()).acheteurId()).nom();
        return new OffreVue(offre, offre.filiere().libelle(), offre.filiere().name().toLowerCase(),
                images.offre(offre), Affichage.quantite(offre), Affichage.prixUnite(offre), etat, reservee, demandes,
                pourAcheteur, offre.reponseRefusee());
    }

    private List<PrixDuJour> prixDuJour() {
        Map<Filiere, List<Offre>> parFiliere = new EnumMap<>(Filiere.class);
        for (Offre offre : serviceMarche.offresDisponibles()) {
            parFiliere.computeIfAbsent(offre.filiere(), f -> new ArrayList<>()).add(offre);
        }
        List<PrixDuJour> prix = new ArrayList<>();
        parFiliere.forEach((filiere, offres) -> {
            BigDecimal total = offres.stream().map(o -> o.prixDemandeParKg().valeur())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Fcfa moyenne = Fcfa.de(total.divide(BigDecimal.valueOf(offres.size()), 0, RoundingMode.HALF_UP));
            prix.add(new PrixDuJour(filiere.libelle(), filiere.name().toLowerCase(), Affichage.fcfa(moyenne),
                    offres.size()));
        });
        prix.sort(Comparator.comparing(PrixDuJour::nombreOffres).reversed());
        return prix;
    }

    private static String depuis(Instant instant) {
        long minutes = Duration.between(instant, Instant.now()).toMinutes();
        if (minutes < 1) return "à l'instant";
        if (minutes < 60) return "il y a " + minutes + " min";
        long heures = minutes / 60;
        if (heures < 24) return "il y a " + heures + " h";
        long jours = heures / 24;
        return jours == 1 ? "hier" : "il y a " + jours + " jours";
    }
}
