package sn.agricol.app.web;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.app.sms.ServiceSmsEntrant;
import sn.agricol.notification.JournalSms;
import sn.agricol.notification.MessageSms;
import sn.agricol.shared.NumeroTelephone;

@Controller
@Profile("local")
@RequestMapping("/outils/console-sms")
public class ControleurConsoleSms {

    private static final Pattern CODE_A_REPONDRE = Pattern.compile("Repondez OUI (\\S+) ou NON");
    private static final Pattern DEMANDE_A_VENDRE = Pattern.compile("VENDRE (D[A-Z0-9]{4,5})");
    private static final int BOUTONS_DEMANDES = 6;

    private final ServiceActeurs serviceActeurs;
    private final ServiceSmsEntrant serviceSms;
    private final JournalSms journal;

    public ControleurConsoleSms(ServiceActeurs serviceActeurs, ServiceSmsEntrant serviceSms,
                                JournalSms journal) {
        this.serviceActeurs = serviceActeurs;
        this.serviceSms = serviceSms;
        this.journal = journal;
    }

    @GetMapping
    public String afficher(@RequestParam(name = "numero", required = false) String numero, Model modele) {
        List<Acteur> producteurs = serviceActeurs.tous().stream()
                .filter(acteur -> acteur.role() == Role.PRODUCTEUR)
                .toList();
        String choisi = numero;
        if (choisi == null && !producteurs.isEmpty()) {
            choisi = producteurs.get(0).telephone().format();
        }
        List<MessageSms> echanges = choisi == null ? List.of() : journal.echanges(choisi);
        modele.addAttribute("producteurs", producteurs);
        modele.addAttribute("numero", choisi);
        modele.addAttribute("echanges", echanges);
        modele.addAttribute("codeEnAttente", codeEnAttente(echanges));
        modele.addAttribute("demandesAVendre", demandesAVendre(echanges));
        return "console-sms";
    }

    @PostMapping
    public String envoyer(@RequestParam("numero") String numero, @RequestParam("texte") String texte) {
        NumeroTelephone expediteur = NumeroTelephone.de(numero);
        journal.entrant(expediteur, texte);
        try {
            serviceSms.traiter(expediteur.format(), texte);
        } catch (RuntimeException e) {
            journal.sortant(expediteur, "Erreur : " + e.getMessage());
        }
        return "redirect:/outils/console-sms?numero="
                + URLEncoder.encode(expediteur.format(), StandardCharsets.UTF_8);
    }

    private List<String> demandesAVendre(List<MessageSms> echanges) {
        Set<String> codes = new LinkedHashSet<>();
        for (MessageSms message : echanges) {
            Matcher trouve = DEMANDE_A_VENDRE.matcher(message.texte().toUpperCase());
            if (!trouve.find()) {
                continue;
            }
            if (message.entrant()) {
                codes.remove(trouve.group(1));
            } else {
                codes.remove(trouve.group(1));
                codes.add(trouve.group(1));
            }
        }
        List<String> recents = new ArrayList<>(codes);
        return recents.subList(Math.max(0, recents.size() - BOUTONS_DEMANDES), recents.size());
    }

    private String codeEnAttente(List<MessageSms> echanges) {
        String enAttente = null;
        for (MessageSms message : echanges) {
            if (message.entrant()) {
                if (enAttente != null && message.texte().toUpperCase().contains(enAttente.toUpperCase())) {
                    enAttente = null;
                }
            } else {
                Matcher trouve = CODE_A_REPONDRE.matcher(message.texte());
                if (trouve.find()) {
                    enAttente = trouve.group(1);
                }
            }
        }
        return enAttente;
    }
}
