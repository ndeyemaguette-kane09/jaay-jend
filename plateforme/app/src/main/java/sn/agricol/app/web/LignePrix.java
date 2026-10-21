package sn.agricol.app.web;

import java.util.List;
import sn.agricol.marche.domaine.ReleveDesPrix;
import sn.agricol.marche.domaine.ReleveDesPrix.PrixProduit;
import sn.agricol.shared.Kilogrammes;

public record LignePrix(String produit, String filiere, String prix, String detail, String fourchette) {

    static List<LignePrix> depuis(List<PrixProduit> releve) {
        return releve.stream().map(LignePrix::depuis).toList();
    }

    static LignePrix depuis(PrixProduit p) {
        String detail = p.aDesVentes()
                ? "payé, " + Affichage.kg(Kilogrammes.de(p.kilosVendus())) + " vendus en "
                        + ReleveDesPrix.JOURS_DE_VENTES + " jours"
                : "demandé, aucune vente cette semaine";
        String fourchette = !p.aDesOffres() ? null
                : p.prixDemandeMinimum().equals(p.prixDemandeMaximum())
                        ? p.nombreOffres() + (p.nombreOffres() > 1 ? " offres à " : " offre à ")
                                + Affichage.fcfa(p.prixDemandeMinimum())
                        : p.nombreOffres() + " offres de " + Affichage.fcfa(p.prixDemandeMinimum()) + " à "
                                + Affichage.fcfa(p.prixDemandeMaximum());
        return new LignePrix(p.filiere().libelle(), p.filiere().name().toLowerCase(),
                Affichage.fcfa(p.prixDeReference()), detail, fourchette);
    }
}
