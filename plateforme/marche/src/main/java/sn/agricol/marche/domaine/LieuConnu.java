package sn.agricol.marche.domaine;

import java.util.Optional;
import sn.agricol.shared.Texte;

public enum LieuConnu {

    MARCHE_THIAROYE("Marché Thiaroye", 14.7500, -17.3500),
    MARCHE_CASTORS("Marché Castors", 14.7100, -17.4600),
    DAKAR("Dakar", 14.6928, -17.4467),
    RUFISQUE("Rufisque", 14.7167, -17.2667),
    SANGALKAM("Sangalkam", 14.7800, -17.2200),
    MBOUR("Mbour", 14.4167, -16.9667),
    THIES("Thiès", 14.7833, -16.9333),
    DIOURBEL("Diourbel", 14.6500, -16.2333),
    TOUBA("Touba", 14.8500, -15.8833),
    KAOLACK("Kaolack", 14.1500, -16.0667),
    LOUGA("Louga", 15.6100, -16.2200),
    POTOU("Potou", 15.6300, -16.5300),
    SAINT_LOUIS("Saint-Louis", 16.0333, -16.5000),
    ROSS_BETHIO("Ross Béthio", 16.2700, -16.1300),
    DAGANA("Dagana", 16.5200, -15.5000),
    PODOR("Podor", 16.6500, -14.9600),
    ZIGUINCHOR("Ziguinchor", 12.5833, -16.2667);

    private final String libelle;
    private final double latitude;
    private final double longitude;

    LieuConnu(String libelle, double latitude, double longitude) {
        this.libelle = libelle;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String libelle() { return libelle; }

    public Lieu lieu() { return new Lieu(libelle, latitude, longitude); }

    public static Optional<LieuConnu> chercher(String saisie) {
        if (saisie == null || saisie.isBlank()) return Optional.empty();
        String recherche = Texte.normaliser(saisie);
        for (LieuConnu candidat : values()) {
            if (Texte.normaliser(candidat.libelle).equals(recherche)
                    || Texte.normaliser(candidat.name()).equals(recherche)) {
                return Optional.of(candidat);
            }
        }
        return Optional.empty();
    }
}
