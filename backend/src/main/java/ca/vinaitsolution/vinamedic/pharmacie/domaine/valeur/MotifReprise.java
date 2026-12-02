package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/**
 * Motif d'une reprise du référentiel (ADR 0057) : de {@value #MINIMUM} à {@value #MAXIMUM} caractères, sans caractère de contrôle.
 * Il dit pourquoi une saisie est annulée ou corrigée ; il est conservé au journal des reprises, jamais au journal applicatif.
 */
public record MotifReprise(String valeur) {

    public static final String CHAMP = "motif";
    public static final String REQUIS = "commun.validation.requis";
    public static final String INVALIDE = "pharmacie.reprise.motif-invalide";
    public static final int MINIMUM = 10;
    public static final int MAXIMUM = 500;

    public MotifReprise {
        if (valeur == null) {
            throw ValidationEchouee.surLeChamp(CHAMP, REQUIS);
        }
        valeur = valeur.strip();
        if (valeur.length() < MINIMUM || valeur.length() > MAXIMUM || valeur.chars().anyMatch(Character::isISOControl)) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }
}
