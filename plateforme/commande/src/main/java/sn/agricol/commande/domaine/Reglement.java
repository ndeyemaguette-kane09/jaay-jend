package sn.agricol.commande.domaine;

import java.math.BigDecimal;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;

public record Reglement(
        Kilogrammes poidsCommande,
        Kilogrammes poidsConforme,
        Kilogrammes poidsRebute,
        Kilogrammes poidsManquant,
        Fcfa prixParKg,
        Fcfa montantInitial,
        Fcfa montantDu,
        BigDecimal tauxConformite) {

    public boolean livraisonComplete() {
        return poidsManquant.equals(Kilogrammes.ZERO) && poidsRebute.equals(Kilogrammes.ZERO);
    }

    public Fcfa ecart() { return montantInitial.moins(montantDu); }
}
