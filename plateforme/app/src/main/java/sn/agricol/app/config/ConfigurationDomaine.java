package sn.agricol.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.agricol.commande.GenerateurCode;
import sn.agricol.commande.domaine.CalculFiabilite;
import sn.agricol.commande.domaine.ReglementLivraison;
import sn.agricol.marche.GenerateurReference;
import sn.agricol.marche.domaine.MoteurCorrespondance;
import sn.agricol.notification.domaine.AnalyseurSmsEntrant;
import sn.agricol.notification.domaine.RedacteurMessages;

@Configuration
public class ConfigurationDomaine {

    @Bean
    public MoteurCorrespondance moteurCorrespondance() { return new MoteurCorrespondance(); }

    @Bean
    public GenerateurReference generateurReference() { return new GenerateurReference(); }

    @Bean
    public ReglementLivraison reglementLivraison() { return new ReglementLivraison(); }

    @Bean
    public CalculFiabilite calculFiabilite() { return new CalculFiabilite(); }

    @Bean
    public GenerateurCode generateurCode() { return new GenerateurCode(); }

    @Bean
    public AnalyseurSmsEntrant analyseurSmsEntrant() { return new AnalyseurSmsEntrant(); }

    @Bean
    public RedacteurMessages redacteurMessages() { return new RedacteurMessages(); }
}
