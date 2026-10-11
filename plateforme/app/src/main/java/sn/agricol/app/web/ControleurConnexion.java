package sn.agricol.app.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ControleurConnexion {

    @GetMapping("/connexion")
    public String connexion(@RequestParam(value = "echec", required = false) String echec,
                            @RequestParam(value = "deconnecte", required = false) String deconnecte,
                            @RequestParam(value = "attente", required = false) String attente,
                            @RequestParam(value = "inscrit", required = false) String inscrit,
                            @RequestParam(value = "bloque", required = false) String bloque,
                            Model modele) {
        if (echec != null) {
            modele.addAttribute("message", "Numéro ou mot de passe incorrect.");
        }
        if (bloque != null) {
            modele.addAttribute("message", "Trop d'essais avec ce numéro. Attends 15 minutes avant de réessayer.");
        }
        if (deconnecte != null) {
            modele.addAttribute("information", "Tu es déconnecté. À bientôt !");
        }
        if (attente != null) {
            modele.addAttribute("information", "Ton compte n'est pas encore activé. L'équipe vérifie ton "
                    + "inscription : tu recevras un SMS dès que c'est bon.");
        }
        if (inscrit != null) {
            modele.addAttribute("information", "Demande envoyée ! L'équipe vérifie ton inscription. "
                    + "Tu recevras un SMS dès que ton compte sera activé.");
        }
        return "connexion";
    }
}
