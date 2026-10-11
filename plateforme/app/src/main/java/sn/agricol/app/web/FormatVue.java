package sn.agricol.app.web;

import java.time.LocalDate;
import org.springframework.stereotype.Component;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.Offre;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;

@Component("format")
public class FormatVue {

    public String quantite(Offre offre) { return Affichage.quantite(offre); }

    public String quantite(Besoin besoin) { return Affichage.quantite(besoin); }

    public String prix(Offre offre) { return Affichage.prixUnite(offre); }

    public String prix(Besoin besoin) { return Affichage.prixUnite(besoin); }

    public String fcfa(Fcfa montant) { return Affichage.fcfa(montant); }

    public String kg(Kilogrammes quantite) { return Affichage.kg(quantite); }

    public String date(LocalDate date) { return Affichage.dateCourte(date); }
}
