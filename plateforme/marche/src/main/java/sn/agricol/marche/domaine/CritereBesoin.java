package sn.agricol.marche.domaine;

import java.time.LocalDate;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;

public interface CritereBesoin {
    Filiere filiere();
    Kilogrammes quantite();
    Qualite qualiteMinimale();
    Fcfa prixCibleParKg();
    LocalDate debutFenetre();
    LocalDate finFenetre();
    Lieu lieuLivraison();
    int rayonMaximalKm();
}
