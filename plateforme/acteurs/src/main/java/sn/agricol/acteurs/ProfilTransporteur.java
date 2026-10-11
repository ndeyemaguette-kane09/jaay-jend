package sn.agricol.acteurs;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "profil_transporteur")
public class ProfilTransporteur {

    @Id
    @Column(name = "acteur_id")
    private UUID acteurId;

    private String vehicule;

    @Column(name = "capacite_kg")
    private Integer capaciteKg;

    private String zones;

    @Column(nullable = false)
    private boolean disponible = true;

    protected ProfilTransporteur() {}

    public ProfilTransporteur(UUID acteurId) {
        this.acteurId = acteurId;
        this.vehicule = "";
        this.zones = "";
    }

    public UUID acteurId() { return acteurId; }
    public String vehicule() { return vehicule == null ? "" : vehicule; }
    public Integer capaciteKg() { return capaciteKg; }
    public boolean disponible() { return disponible; }

    public List<String> zonesListe() {
        return zones == null || zones.isBlank() ? List.of() : Arrays.asList(zones.split(","));
    }

    public String resume() {
        StringBuilder resume = new StringBuilder(vehicule());
        if (capaciteKg != null) {
            if (resume.length() > 0) {
                resume.append(", ");
            }
            resume.append(capaciteKg).append(" kg");
        }
        return resume.toString();
    }

    public void mettreAJour(String vehicule, Integer capaciteKg, List<String> zones, boolean disponible) {
        this.vehicule = vehicule == null ? "" : vehicule.strip();
        this.capaciteKg = capaciteKg;
        this.zones = String.join(",", zones);
        this.disponible = disponible;
    }
}
