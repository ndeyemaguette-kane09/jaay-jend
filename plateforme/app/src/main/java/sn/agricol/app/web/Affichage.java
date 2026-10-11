package sn.agricol.app.web;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import sn.agricol.shared.Fcfa;
import sn.agricol.shared.Kilogrammes;
import sn.agricol.marche.Besoin;
import sn.agricol.marche.Offre;
import sn.agricol.shared.Contenant;

public final class Affichage {

    private static final Locale FRANCAIS = Locale.FRANCE;
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("EEEE d MMMM", FRANCAIS);
    private static final DateTimeFormatter DATE_COURTE = DateTimeFormatter.ofPattern("d MMMM", FRANCAIS);

    private Affichage() {}

    public static String fcfa(Fcfa montant) {
        return montant == null ? "-" : nombre(montant.valeur()) + " F";
    }

    public static String kg(Kilogrammes quantite) {
        BigDecimal valeur = quantite.valeur();
        if (valeur.compareTo(BigDecimal.valueOf(1000)) >= 0) {
            BigDecimal tonnes = valeur.divide(BigDecimal.valueOf(1000), 1, RoundingMode.HALF_UP).stripTrailingZeros();
            return tonnes.toPlainString().replace('.', ',') + " t";
        }
        return nombre(valeur) + " kg";
    }

    public static String quantite(Kilogrammes kg, Contenant contenant, BigDecimal poidsKg) {
        if (contenant == null || poidsKg == null || contenant == Contenant.KG) return kg(kg);
        BigDecimal nombre = kg.valeur().divide(poidsKg, 1, RoundingMode.HALF_UP).stripTrailingZeros();
        String libelle = nombre.compareTo(BigDecimal.ONE) <= 0 ? contenant.singulier() : contenant.pluriel();
        String quantite = nombre(nombre) + " " + libelle;
        return contenant == Contenant.TONNE ? quantite : quantite + " de " + nombre(poidsKg) + " kg";
    }

    public static String prixUnite(Fcfa prixParKg, Contenant contenant, BigDecimal poidsKg) {
        if (contenant == null || poidsKg == null || contenant == Contenant.KG) return fcfa(prixParKg) + " le kilo";
        String unite = contenant.article() + " " + contenant.singulier()
                + (contenant == Contenant.TONNE ? "" : " de " + nombre(poidsKg) + " kg");
        return fcfa(prixParKg.multiplie(poidsKg)) + " " + unite;
    }

    public static String quantite(Offre offre) {
        return quantite(offre.quantiteDisponible(), offre.contenant(), offre.poidsContenantKg());
    }

    public static String quantite(Besoin besoin) {
        return quantite(besoin.quantite(), besoin.contenant(), besoin.poidsContenantKg());
    }

    public static String prixUnite(Offre offre) {
        return prixUnite(offre.prixDemandeParKg(), offre.contenant(), offre.poidsContenantKg());
    }

    public static String prixUnite(Besoin besoin) {
        return prixUnite(besoin.prixCibleParKg(), besoin.contenant(), besoin.poidsContenantKg());
    }

    public static boolean parContenant(Contenant contenant) {
        return contenant != null && contenant != Contenant.KG;
    }

    public static String jour(LocalDate date) {
        return JOUR.format(date);
    }

    public static String dateCourte(LocalDate date) {
        return DATE_COURTE.format(date);
    }

    public static String quantiteDe(Kilogrammes quantite, String produit) {
        String initiale = produit.substring(0, 1).toLowerCase(FRANCAIS);
        return kg(quantite) + ("aeiouyhéèêàâîïôû".contains(initiale) ? " d'" : " de ") + produit;
    }

    public static String prenom(String nom) {
        if (nom == null || nom.isBlank()) return "";
        return nom.strip().split("\\s+")[0];
    }

    private static String nombre(BigDecimal valeur) {
        DecimalFormatSymbols symboles = new DecimalFormatSymbols(FRANCAIS);
        symboles.setGroupingSeparator(' ');
        symboles.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.##", symboles);
        return format.format(valeur);
    }
}
