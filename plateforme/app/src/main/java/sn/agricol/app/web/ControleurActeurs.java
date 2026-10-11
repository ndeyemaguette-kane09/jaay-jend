package sn.agricol.app.web;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.marche.domaine.LieuConnu;

@Controller
@RequestMapping("/acteurs")
public class ControleurActeurs {

    private static final int LONGUEUR_MINIMALE_MOT_DE_PASSE = 8;

    private final ServiceActeurs serviceActeurs;
    private final PasswordEncoder encodeur;

    public ControleurActeurs(ServiceActeurs serviceActeurs, PasswordEncoder encodeur) {
        this.serviceActeurs = serviceActeurs;
        this.encodeur = encodeur;
    }

    @GetMapping
    public String liste(Model modele) {
        garnir(modele);
        return "acteurs";
    }

    @PostMapping
    public String creer(@RequestParam("nom") String nom,
                        @RequestParam("telephone") String telephone,
                        @RequestParam("role") Role role,
                        @RequestParam("zone") LieuConnu zone,
                        @RequestParam(value = "motDePasse", required = false) String motDePasse,
                        Model modele) {
        try {
            Acteur acteur = serviceActeurs.enregistrer(nom, telephone, role, zone.libelle());

            boolean accesWebDemande = motDePasse != null && !motDePasse.isBlank();
            if (accesWebDemande) {
                if (motDePasse.length() < LONGUEUR_MINIMALE_MOT_DE_PASSE) {
                    throw new IllegalArgumentException(
                            "le mot de passe doit faire au moins " + LONGUEUR_MINIMALE_MOT_DE_PASSE
                            + " caractères");
                }
                serviceActeurs.ouvrirAccesWeb(acteur.id(), encodeur.encode(motDePasse));
            }
            modele.addAttribute("message", "Compte créé pour " + acteur.nom()
                    + (accesWebDemande ? " avec accès web." : ", accès SMS uniquement."));
        } catch (IllegalArgumentException | IllegalStateException e) {
            modele.addAttribute("erreur", e.getMessage());
        }
        garnir(modele);
        return "acteurs";
    }

    private void garnir(Model modele) {
        modele.addAttribute("acteurs", serviceActeurs.tous());
        modele.addAttribute("roles", Role.values());
        modele.addAttribute("lieux", LieuConnu.values());
    }
}
