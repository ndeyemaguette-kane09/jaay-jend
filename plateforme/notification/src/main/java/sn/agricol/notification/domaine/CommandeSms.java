package sn.agricol.notification.domaine;

import java.math.BigDecimal;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.shared.UniteTerrain;

public sealed interface CommandeSms {

    record DeclarerOffre(Filiere filiere, Kilogrammes quantite, UniteTerrain uniteSaisie,
                         BigDecimal quantiteSaisie, BigDecimal prixParUnite) implements CommandeSms {

        public BigDecimal prixParKg() {
            return prixParUnite.divide(uniteSaisie.facteurKg(), 2, java.math.RoundingMode.HALF_UP);
        }
    }

    record PublierBesoin(Filiere filiere, Kilogrammes quantite, UniteTerrain uniteSaisie,
                         BigDecimal quantiteSaisie, BigDecimal prixParUnite) implements CommandeSms {

        public BigDecimal prixParKg() {
            return prixParUnite.divide(uniteSaisie.facteurKg(), 2, java.math.RoundingMode.HALF_UP);
        }
    }

    record Repondre(String codeProposition, boolean accepte) implements CommandeSms {}

    record ConsulterPrix(Filiere filiere) implements CommandeSms {}

    record ConsulterDemandes(Filiere filiere, int page) implements CommandeSms {}

    record VendreSurDemande(String codeDemande, Kilogrammes quantite, UniteTerrain uniteSaisie,
                            BigDecimal quantiteSaisie, BigDecimal prixParUnite) implements CommandeSms {

        public boolean auxConditionsDeLAcheteur() { return quantite == null; }

        public BigDecimal prixParKg() {
            return prixParUnite == null
                    ? null
                    : prixParUnite.divide(uniteSaisie.facteurKg(), 2, java.math.RoundingMode.HALF_UP);
        }
    }

    record DemanderAide() implements CommandeSms {}

    record NonComprise(String texteRecu, String explication) implements CommandeSms {}
}
