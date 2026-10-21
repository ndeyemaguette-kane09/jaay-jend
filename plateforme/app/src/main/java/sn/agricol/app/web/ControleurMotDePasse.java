package sn.agricol.app.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sn.agricol.app.inscription.ServiceInscriptions;
import sn.agricol.app.inscription.ServiceInscriptions.Confirmation;
import sn.agricol.shared.NumeroTelephone;

@Controller
@RequestMapping("/mot-de-passe")
public class ControleurMotDePasse {

    private static final String NUMERO_A_VERIFIER = "motdepasse.numero";

    private final ServiceInscriptions serviceInscriptions;

    public ControleurMotDePasse(ServiceInscriptions serviceInscriptions) {
        this.serviceInscriptions = serviceInscriptions;
    }

    @GetMapping
    public String formulaire(@RequestParam(value = "trop", required = false) String trop, Model modele) {
        if (trop != null) {
            modele.addAttribute("erreur", MessagesSecurite.TROP_DE_DEMANDES);
        }
        return "mot-de-passe";
    }

    @PostMapping
    public String demander(@RequestParam("telephone") String telephone, HttpSession session, Model modele) {
        try {
            NumeroTelephone numero = serviceInscriptions.demanderNouveauMotDePasse(telephone);
            session.setAttribute(NUMERO_A_VERIFIER, numero.format());
            return "redirect:/mot-de-passe/code";
        } catch (IllegalArgumentException e) {
            modele.addAttribute("erreur", "Ce numéro n'est pas valide.");
            return "mot-de-passe";
        }
    }

    @GetMapping("/code")
    public String saisirCode(@RequestParam(value = "renvoye", required = false) String renvoye,
                             HttpSession session, Model modele) {
        NumeroTelephone numero = numeroEnCours(session);
        if (numero == null) {
            return "redirect:/mot-de-passe";
        }
        if (renvoye != null) {
            modele.addAttribute("information", "Nouveau code envoyé.");
        }
        garnir(modele, numero);
        return "inscription-code";
    }

    @PostMapping("/code")
    public String changer(@RequestParam("code") String code,
                          @RequestParam("motDePasse") String motDePasse,
                          @RequestParam("confirmation") String confirmation,
                          HttpSession session, Model modele) {
        NumeroTelephone numero = numeroEnCours(session);
        if (numero == null) {
            return "redirect:/mot-de-passe";
        }
        try {
            Confirmation resultat = serviceInscriptions.changerMotDePasse(numero, code, motDePasse, confirmation);
            if (resultat.valide()) {
                session.removeAttribute(NUMERO_A_VERIFIER);
                return "redirect:/connexion?nouveau";
            }
            modele.addAttribute("erreur", MessagesSecurite.pourCode(resultat));
            if (resultat.termine()) {
                session.removeAttribute(NUMERO_A_VERIFIER);
                return "mot-de-passe";
            }
        } catch (IllegalArgumentException e) {
            modele.addAttribute("erreur", Character.toUpperCase(e.getMessage().charAt(0)) + e.getMessage().substring(1)
                    + ".");
        } catch (IllegalStateException e) {
            modele.addAttribute("erreur", "Ce code n'est pas valide. Vérifie le numéro et redemande un code.");
            session.removeAttribute(NUMERO_A_VERIFIER);
            return "mot-de-passe";
        }
        garnir(modele, numero);
        return "inscription-code";
    }

    @PostMapping("/code/renvoyer")
    public String renvoyer(HttpSession session, Model modele) {
        NumeroTelephone numero = numeroEnCours(session);
        if (numero == null) {
            return "redirect:/mot-de-passe";
        }
        if (serviceInscriptions.renvoyerCode(numero)) {
            return "redirect:/mot-de-passe/code?renvoye";
        }
        modele.addAttribute("erreur", "Attends une minute avant de demander un nouveau code.");
        garnir(modele, numero);
        return "inscription-code";
    }

    private static NumeroTelephone numeroEnCours(HttpSession session) {
        Object numero = session.getAttribute(NUMERO_A_VERIFIER);
        return numero == null ? null : NumeroTelephone.de(numero.toString());
    }

    private static void garnir(Model modele, NumeroTelephone numero) {
        modele.addAttribute("numeroMasque", MessagesSecurite.masquer(numero));
        modele.addAttribute("actionCode", "/mot-de-passe/code");
        modele.addAttribute("actionRenvoi", "/mot-de-passe/code/renvoyer");
        modele.addAttribute("avecMotDePasse", true);
        modele.addAttribute("longueurMinimale", ServiceInscriptions.LONGUEUR_MINIMALE_MOT_DE_PASSE);
    }
}
