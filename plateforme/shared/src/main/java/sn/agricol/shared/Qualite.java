package sn.agricol.shared;

public enum Qualite {
    A(3), B(2), C(1);

    private final int rang;

    Qualite(int rang) { this.rang = rang; }

    public boolean satisfait(Qualite exigee) {
        return this.rang >= exigee.rang;
    }

    public static Qualite depuisSaisie(String saisie) {
        if (saisie == null || saisie.isBlank()) return C;
        return valueOf(saisie.trim().toUpperCase());
    }
}
