package sn.agricol.marche.domaine;

public record Lieu(String nom, double latitude, double longitude) {

    private static final double RAYON_TERRE_KM = 6371.0;

    public double distanceKm(Lieu autre) {
        double dLat = Math.toRadians(autre.latitude - latitude);
        double dLon = Math.toRadians(autre.longitude - longitude);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(autre.latitude))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return RAYON_TERRE_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
