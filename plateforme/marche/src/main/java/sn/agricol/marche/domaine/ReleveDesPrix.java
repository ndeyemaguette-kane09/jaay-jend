package sn.agricol.marche.domaine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Filiere;

/**
 * Prix du jour par produit. Le prix payé est la moyenne des ventes confirmées sur les 7 derniers jours,
 * pondérée par le poids : une vente de 4 tonnes pèse plus qu'une vente de 50 kg. Le prix demandé est
 * la moyenne simple des offres en ligne, avec la fourchette basse et haute.
 */
public final class ReleveDesPrix {

    public static final int JOURS_DE_VENTES = 7;

    public record Vente(Filiere filiere, BigDecimal prixParKg, BigDecimal kilos) {}

    public record PrixProduit(Filiere filiere, Fcfa prixPaye, BigDecimal kilosVendus, int nombreVentes,
                              Fcfa prixDemande, Fcfa prixDemandeMinimum, Fcfa prixDemandeMaximum, int nombreOffres) {

        public boolean aDesVentes() { return nombreVentes > 0; }

        public boolean aDesOffres() { return nombreOffres > 0; }

        public Fcfa prixDeReference() { return aDesVentes() ? prixPaye : prixDemande; }
    }

    private ReleveDesPrix() {}

    public static List<PrixProduit> calculer(List<Vente> ventes, Map<Filiere, List<BigDecimal>> prixDesOffres) {
        Map<Filiere, List<Vente>> ventesParFiliere = new EnumMap<>(Filiere.class);
        for (Vente vente : ventes) {
            ventesParFiliere.computeIfAbsent(vente.filiere(), f -> new ArrayList<>()).add(vente);
        }
        List<PrixProduit> releve = new ArrayList<>();
        for (Filiere filiere : Filiere.values()) {
            List<Vente> vendues = ventesParFiliere.getOrDefault(filiere, List.of());
            List<BigDecimal> offres = prixDesOffres.getOrDefault(filiere, List.of());
            if (vendues.isEmpty() && offres.isEmpty()) {
                continue;
            }
            BigDecimal kilos = vendues.stream().map(Vente::kilos).reduce(BigDecimal.ZERO, BigDecimal::add);
            Fcfa paye = null;
            if (kilos.signum() > 0) {
                BigDecimal valeur = vendues.stream().map(v -> v.prixParKg().multiply(v.kilos()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                paye = Fcfa.de(valeur.divide(kilos, 0, RoundingMode.HALF_UP));
            }
            Fcfa demande = null;
            Fcfa minimum = null;
            Fcfa maximum = null;
            if (!offres.isEmpty()) {
                BigDecimal total = offres.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                demande = Fcfa.de(total.divide(BigDecimal.valueOf(offres.size()), 0, RoundingMode.HALF_UP));
                minimum = Fcfa.de(offres.stream().min(Comparator.naturalOrder()).orElseThrow()
                        .setScale(0, RoundingMode.HALF_UP));
                maximum = Fcfa.de(offres.stream().max(Comparator.naturalOrder()).orElseThrow()
                        .setScale(0, RoundingMode.HALF_UP));
            }
            releve.add(new PrixProduit(filiere, paye, kilos, paye == null ? 0 : vendues.size(), demande, minimum,
                    maximum, offres.size()));
        }
        releve.sort(Comparator.comparingInt((PrixProduit p) -> p.nombreVentes() + p.nombreOffres()).reversed());
        return releve;
    }
}
