package sn.agricol.app.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import sn.agricol.marche.domaine.LieuConnu;
import sn.agricol.shared.Filiere;
import sn.agricol.shared.Qualite;
import sn.agricol.shared.Contenant;

public class FormulaireBesoin {

    @NotNull private Filiere filiere = Filiere.OIGNON;
    @NotNull @Positive private BigDecimal quantite;
    @NotNull private Contenant contenant = Contenant.SAC;
    private BigDecimal poidsContenant = new BigDecimal("50");
    @NotNull private Qualite qualiteMinimale = Qualite.B;
    @NotNull @Positive private BigDecimal prixCibleParUnite;
    @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate debutFenetre = LocalDate.now();
    @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate finFenetre = LocalDate.now().plusDays(14);
    @NotNull private LieuConnu lieuLivraison = LieuConnu.MARCHE_THIAROYE;
    @Positive private int rayonMaximalKm = 300;

    public Filiere getFiliere() { return filiere; }
    public void setFiliere(Filiere filiere) { this.filiere = filiere; }
    public BigDecimal getQuantite() { return quantite; }
    public void setQuantite(BigDecimal quantite) { this.quantite = quantite; }
    public Contenant getContenant() { return contenant; }
    public void setContenant(Contenant contenant) { this.contenant = contenant; }
    public BigDecimal getPoidsContenant() { return poidsContenant; }
    public void setPoidsContenant(BigDecimal poidsContenant) { this.poidsContenant = poidsContenant; }
    public Qualite getQualiteMinimale() { return qualiteMinimale; }
    public void setQualiteMinimale(Qualite qualiteMinimale) { this.qualiteMinimale = qualiteMinimale; }
    public BigDecimal getPrixCibleParUnite() { return prixCibleParUnite; }
    public void setPrixCibleParUnite(BigDecimal prixCibleParUnite) { this.prixCibleParUnite = prixCibleParUnite; }
    public LocalDate getDebutFenetre() { return debutFenetre; }
    public void setDebutFenetre(LocalDate debutFenetre) { this.debutFenetre = debutFenetre; }
    public LocalDate getFinFenetre() { return finFenetre; }
    public void setFinFenetre(LocalDate finFenetre) { this.finFenetre = finFenetre; }
    public LieuConnu getLieuLivraison() { return lieuLivraison; }
    public void setLieuLivraison(LieuConnu lieuLivraison) { this.lieuLivraison = lieuLivraison; }
    public int getRayonMaximalKm() { return rayonMaximalKm; }
    public void setRayonMaximalKm(int rayonMaximalKm) { this.rayonMaximalKm = rayonMaximalKm; }
}
