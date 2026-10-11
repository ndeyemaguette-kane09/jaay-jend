package sn.agricol.marche.domaine;

import java.time.LocalDate;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.Qualite;

public interface PropositionOffre {
    String reference();
    Filiere filiere();
    Kilogrammes quantiteDisponible();
    Qualite qualite();
    Fcfa prixDemandeParKg();
    LocalDate disponibleLe();
    Lieu lieuEnlevement();
    int indiceFiabilite();
}
