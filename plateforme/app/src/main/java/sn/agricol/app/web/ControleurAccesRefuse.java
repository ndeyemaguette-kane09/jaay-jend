package sn.agricol.app.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ControleurAccesRefuse {

    @GetMapping("/acces-refuse")
    public String afficher() {
        return "acces-refuse";
    }
}
