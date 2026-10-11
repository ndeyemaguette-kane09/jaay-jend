package sn.agricol.app.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import sn.agricol.acteurs.Acteur;
import sn.agricol.acteurs.DepotActeurs;
import sn.agricol.acteurs.Role;
import sn.agricol.acteurs.ServiceActeurs;

@Component
public class AmorceAdmin implements ApplicationRunner {

    private static final Logger JOURNAL = LoggerFactory.getLogger(AmorceAdmin.class);
    public static final int LONGUEUR_MINIMALE = 12;

    private final DepotActeurs depot;
    private final ServiceActeurs serviceActeurs;
    private final PasswordEncoder encodeur;
    private final String telephone;
    private final String motDePasse;

    public AmorceAdmin(DepotActeurs depot, ServiceActeurs serviceActeurs, PasswordEncoder encodeur,
                       @Value("${agricol.admin.telephone:}") String telephone,
                       @Value("${agricol.admin.mot-de-passe:}") String motDePasse) {
        this.depot = depot;
        this.serviceActeurs = serviceActeurs;
        this.encodeur = encodeur;
        this.telephone = telephone;
        this.motDePasse = motDePasse;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        if (telephone.isBlank() || !depot.findByRole(Role.ADMIN).isEmpty()) {
            return;
        }
        if (motDePasse.length() < LONGUEUR_MINIMALE) {
            JOURNAL.error("admin non créé : ADMIN_MOT_DE_PASSE doit faire au moins {} caractères", LONGUEUR_MINIMALE);
            return;
        }
        Acteur admin = serviceActeurs.enregistrer("Administration", telephone, Role.ADMIN, "Dakar");
        serviceActeurs.ouvrirAccesWeb(admin.id(), encodeur.encode(motDePasse));
        JOURNAL.warn("premier compte admin créé pour {}", admin.telephone().format());
    }
}
