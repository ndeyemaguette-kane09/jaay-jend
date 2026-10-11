package sn.agricol.app.config;

import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.CanalContact;
import sn.agricol.acteurs.DepotActeurs;
import sn.agricol.acteurs.Role;
import org.springframework.security.crypto.password.PasswordEncoder;
import sn.agricol.acteurs.ServiceActeurs;
import sn.agricol.marche.ServiceMarche;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;

@Configuration
@ConditionalOnProperty(name = "agricol.jeu-essai", havingValue = "true")
public class JeuEssaiLocal {

    private static final Logger JOURNAL = LoggerFactory.getLogger(JeuEssaiLocal.class);

    private static final String MOT_DE_PASSE_DEV = "agricol2026";

    @Bean
    public ApplicationRunner chargerJeuEssai(DepotActeurs depotActeurs, ServiceActeurs serviceActeurs,
                                             ServiceMarche serviceMarche, PasswordEncoder encodeur) {
        return arguments -> {
            if (depotActeurs.count() > 0) return;

            Acteur admin = serviceActeurs.enregistrer("Administration", "771000000", Role.ADMIN, "Dakar");
            Acteur acheteur = serviceActeurs.enregistrer("Grossiste Thiaroye", "771000001",
                    Role.ACHETEUR, "Dakar");

            String motDePasseDev = encodeur.encode(MOT_DE_PASSE_DEV);
            serviceActeurs.ouvrirAccesWeb(admin.id(), motDePasseDev);
            serviceActeurs.ouvrirAccesWeb(acheteur.id(), motDePasseDev);
            Acteur potou = serviceActeurs.enregistrer("Coopérative de Potou", "771000002",
                    Role.PRODUCTEUR, "Potou");
            serviceActeurs.ouvrirAccesWeb(potou.id(), motDePasseDev);
            Acteur sangalkam = serviceActeurs.enregistrer("Ferme de Sangalkam", "771000003",
                    Role.PRODUCTEUR, "Sangalkam");
            Acteur transporteur = serviceActeurs.enregistrer("Transports Ndiaye", "771000004",
                    Role.TRANSPORTEUR, "Dakar");
            serviceActeurs.ouvrirAccesWeb(transporteur.id(), motDePasseDev);
            Acteur relais = serviceActeurs.enregistrer("Agent relais", "771000005", Role.RELAIS, "Dakar");
            serviceActeurs.ouvrirAccesWeb(relais.id(), motDePasseDev);
            Acteur mame = serviceActeurs.enregistrer("Mame Diarra", "771000006", Role.PRODUCTEUR, "Thiès");
            serviceActeurs.changerCanal(mame.id(), CanalContact.APPEL);

            serviceMarche.declarerOffre(potou.id(), Filiere.OIGNON, Kilogrammes.de(4000), Qualite.A,
                    Fcfa.de(160), LocalDate.now(), LieuConnu.POTOU.lieu(), 85, "SMS");
            serviceMarche.declarerOffre(sangalkam.id(), Filiere.OIGNON, Kilogrammes.de(1500), Qualite.B,
                    Fcfa.de(190), LocalDate.now(), LieuConnu.SANGALKAM.lieu(), 60, "WEB");

            JOURNAL.warn("jeu d'essai chargé : 7 acteurs, 2 offres");
            JOURNAL.warn("connexion locale : 77 100 00 00 (admin), 77 100 00 01 (acheteur), 77 100 00 02 (agriculteur), "
                    + "77 100 00 04 (transporteur) ou 77 100 00 05 (agent relais), "
                    + "mot de passe {}, à changer avant toute mise en ligne", MOT_DE_PASSE_DEV);
        };
    }
}
