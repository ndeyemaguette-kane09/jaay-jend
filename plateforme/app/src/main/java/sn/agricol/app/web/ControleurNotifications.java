package sn.agricol.app.web;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import sn.agricol.app.securite.ActeurCourant;
import sn.agricol.notification.Notification;
import sn.agricol.notification.ServiceNotifications;

@Controller
public class ControleurNotifications {

    public record Ligne(String texte, String lien, String heure, String sujet, boolean nouvelle) {}

    public record Jour(String titre, List<Ligne> lignes) {}

    private static final ZoneId DAKAR = ZoneId.of("Africa/Dakar");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE);

    private final ServiceNotifications serviceNotifications;
    private final ActeurCourant acteurCourant;

    public ControleurNotifications(ServiceNotifications serviceNotifications, ActeurCourant acteurCourant) {
        this.serviceNotifications = serviceNotifications;
        this.acteurCourant = acteurCourant;
    }

    @GetMapping("/notifications")
    public String lister(Model modele) {
        var acteurId = acteurCourant.exiger().id();
        List<Notification> notifications = serviceNotifications.recentes(acteurId);
        serviceNotifications.toutMarquerLu(acteurId);

        LocalDate aujourdHui = LocalDate.now(DAKAR);
        Map<LocalDate, List<Ligne>> parJour = new LinkedHashMap<>();
        for (Notification n : notifications) {
            var moment = n.creeeLe().atZone(DAKAR);
            parJour.computeIfAbsent(moment.toLocalDate(), j -> new ArrayList<>())
                    .add(new Ligne(n.texte(), n.lien(), HEURE.format(moment), sujet(n.lien()), !n.lue()));
        }
        List<Jour> jours = new ArrayList<>();
        parJour.forEach((jour, lignes) -> {
            String titre = jour.equals(aujourdHui) ? "Aujourd'hui"
                    : jour.equals(aujourdHui.minusDays(1)) ? "Hier" : DATE.format(jour);
            jours.add(new Jour(Character.toUpperCase(titre.charAt(0)) + titre.substring(1), lignes));
        });
        modele.addAttribute("jours", jours);
        return "notifications";
    }

    private static String sujet(String lien) {
        if (lien == null) return "info";
        if (lien.startsWith("/commandes") || lien.startsWith("/agriculteur/commandes")) return "commande";
        if (lien.startsWith("/besoins") || lien.startsWith("/agriculteur/demandes")) return "demande";
        if (lien.startsWith("/agriculteur")) return "proposition";
        return "info";
    }
}
