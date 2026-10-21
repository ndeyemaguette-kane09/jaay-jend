package sn.agricol.app.web;

import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import sn.agricol.app.prix.ServicePrix;

@Controller
public class ControleurPrix {

    private static final ZoneId DAKAR = ZoneId.of("Africa/Dakar");

    private final ServicePrix servicePrix;

    public ControleurPrix(ServicePrix servicePrix) {
        this.servicePrix = servicePrix;
    }

    @GetMapping("/prix")
    public String prixDuJour(Model modele) {
        modele.addAttribute("lignes", LignePrix.depuis(servicePrix.duJour()));
        modele.addAttribute("jour", Affichage.jour(LocalDate.now(DAKAR)));
        return "prix";
    }
}
