package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

/**
 * Délai de réadmission en jours après la sortie (ST-18, A.4.11) : 30 jours par défaut, comme la grille du client ; tout délai de 1 à 365
 * jours est admis pour d'autres usages (7, 60, 90 jours).
 */
public record DelaiReadmission(int jours) {

    public static final int DEFAUT = 30;
    public static final int MINIMUM = 1;
    public static final int MAXIMUM = 365;

    /** Délai demandé, ou le délai par défaut s'il n'est pas précisé. */
    public static DelaiReadmission ouDefaut(Integer jours) {
        return new DelaiReadmission(jours == null ? DEFAUT : jours);
    }

    public boolean estValide() {
        return jours >= MINIMUM && jours <= MAXIMUM;
    }
}
