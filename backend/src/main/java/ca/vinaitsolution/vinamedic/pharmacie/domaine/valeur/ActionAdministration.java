package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Arrays;

/**
 * Nature d'une ligne de l'historique des administrations — invariant du cycle de vie, pas une donnée du tenant : une
 * administration reçue, ou une correction reçue plus tard qui la clôt sans la réécrire (ADR 0042).
 */
public enum ActionAdministration {
    AJOUT,
    REMPLACEMENT,
    ANNULATION;

    public static final String INVALIDE = "pharmacie.administration.action-invalide";

    /** Action de ce nom, telle que remise par le port publié ; tout autre texte est refusé à code stable. */
    public static ActionAdministration depuis(String nom) {
        return Arrays.stream(values()).filter(action -> action.name().equals(nom)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("action", INVALIDE));
    }
}
