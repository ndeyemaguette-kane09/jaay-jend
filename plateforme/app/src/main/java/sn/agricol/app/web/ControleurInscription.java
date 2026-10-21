package sn.agricol.app.web;

import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sn.agricol.acteurs.Role;
import sn.agricol.app.inscription.ServiceInscriptions;
import sn.agricol.app.inscription.ServiceInscriptions.Confirmation;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.shared.NumeroTelephone;

@Controller
@RequestMapping("/inscription")
public class ControleurInscription {

    static final String NUMERO_A_VERIFIER = "inscription.numero";

    public record ChoixMetier(Role role, String titre, String detail) {}

    private static final List<ChoixMetier> METIERS = List.of(
            new ChoixMetier(Role.PRODUCTEUR, "Je cultive", "Je vends mes récoltes"),
            new ChoixMetier(Role.ACHETEUR, "J'achète pour revendre", "Grossiste, marché, restaurant, boutique"),
            new ChoixMetier(Role.TRANSPORTEUR, "Je transporte", "Camion, pick-up, charrette"));

    private final ServiceInscriptions serviceInscriptions;

    public ControleurInscription(ServiceInscriptions serviceInscriptions) {
        this.serviceInscriptions = serviceInscriptions;
    }

    @GetMapping
    public String formulaire(@RequestParam(value = "trop", required = false) String trop, Model modele) {
        if (trop != null) {
            modele.addAttribute("erreur", MessagesSecurite.TROP_DE_DEMANDES);
        }
        garnir(modele, Role.PRODUCTEUR, "", "", null);
        return "inscription";
    }

    @PostMapping
    public String inscrire(@RequestParam("role") Role role,
                           @RequestParam("nom") String nom,
                           @RequestParam("telephone") String telephone,
                           @RequestParam("zone") LieuConnu zone,
                           @RequestParam("motDePasse") String motDePasse,
                           @RequestParam("confirmation") String confirmation,
                           HttpSession session, Model modele) {
        try {
            NumeroTelephone numero = serviceInscriptions.demanderInscription(nom, telephone, role, zone, motDePasse,
                    confirmation);
            session.setAttribute(NUMERO_A_VERIFIER, numero.format());
            return "redirect:/inscription/code";
        } catch (IllegalArgumentException | IllegalStateException e) {
            modele.addAttribute("erreur", messagePour(e));
            garnir(modele, role, nom, telephone, zone);
            return "inscription";
        }
    }

    @GetMapping("/code")
    public String saisirCode(@RequestParam(value = "renvoye", required = false) String renvoye,
                             HttpSession session, Model modele) {
        NumeroTelephone numero = numeroEnCours(session);
        if (numero == null) {
            return "redirect:/inscription";
        }
        if (renvoye != null) {
            modele.addAttribute("information", "Nouveau code envoyé.");
        }
        garnirCode(modele, numero);
        return "inscription-code";
    }

    @PostMapping("/code")
    public String verifierCode(@RequestParam("code") String code, HttpSession session, Model modele) {
        NumeroTelephone numero = numeroEnCours(session);
        if (numero == null) {
            return "redirect:/inscription";
        }
        try {
            Confirmation confirmation = serviceInscriptions.confirmerInscription(numero, code);
            if (confirmation.valide()) {
                session.removeAttribute(NUMERO_A_VERIFIER);
                return "redirect:/connexion?inscrit";
            }
            String message = MessagesSecurite.pourCode(confirmation);
            if (confirmation.termine()) {
                session.removeAttribute(NUMERO_A_VERIFIER);
                modele.addAttribute("erreur", message);
                garnir(modele, Role.PRODUCTEUR, "", numero.format(), null);
                return "inscription";
            }
            modele.addAttribute("erreur", message);
        } catch (IllegalStateException e) {
            session.removeAttribute(NUMERO_A_VERIFIER);
            return "redirect:/inscription";
        }
        garnirCode(modele, numero);
        return "inscription-code";
    }

    @PostMapping("/code/renvoyer")
    public String renvoyer(HttpSession session, Model modele) {
        NumeroTelephone numero = numeroEnCours(session);
        if (numero == null) {
            return "redirect:/inscription";
        }
        if (serviceInscriptions.renvoyerCode(numero)) {
            return "redirect:/inscription/code?renvoye";
        }
        modele.addAttribute("erreur", "Attends une minute avant de demander un nouveau code.");
        garnirCode(modele, numero);
        return "inscription-code";
    }

    private static NumeroTelephone numeroEnCours(HttpSession session) {
        Object numero = session.getAttribute(NUMERO_A_VERIFIER);
        return numero == null ? null : NumeroTelephone.de(numero.toString());
    }

    private static void garnirCode(Model modele, NumeroTelephone numero) {
        modele.addAttribute("numeroMasque", MessagesSecurite.masquer(numero));
        modele.addAttribute("actionCode", "/inscription/code");
        modele.addAttribute("actionRenvoi", "/inscription/code/renvoyer");
        modele.addAttribute("avecMotDePasse", false);
    }

    private static String messagePour(RuntimeException e) {
        String message = e.getMessage();
        if (message != null && message.startsWith("numero deja enregistre")) {
            return "Ce numéro a déjà un compte. Connecte-toi, ou utilise « Mot de passe oublié ».";
        }
        if (message == null || message.isBlank()) {
            return "Ta demande n'a pas pu être enregistrée.";
        }
        return Character.toUpperCase(message.charAt(0)) + message.substring(1) + ".";
    }

    private static void garnir(Model modele, Role role, String nom, String telephone, LieuConnu zone) {
        modele.addAttribute("metiers", METIERS);
        modele.addAttribute("roleChoisi", role);
        modele.addAttribute("nom", nom);
        modele.addAttribute("telephone", telephone);
        modele.addAttribute("zoneChoisie", zone);
        modele.addAttribute("lieux", LieuConnu.values());
        modele.addAttribute("longueurMinimale", ServiceInscriptions.LONGUEUR_MINIMALE_MOT_DE_PASSE);
    }
}
