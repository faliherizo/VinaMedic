package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Ce qu'une version de règle fixe (EF-19, EF-23) : stratégie, valeurs de ses paramètres, priorité (code de l'échelle du tenant),
 * suggestion, date d'effet, délai de réarmement après clôture, et si la règle est active (une version inactive la retire à sa
 * date d'effet). La validation des paramètres par la stratégie et de la priorité par l'échelle est faite par l'application.
 */
public record ContenuRegle(TypeCritere strategie, Parametres parametres, String priorite, LocalDate effetDu,
                           TexteBilingue suggestion, int delaiRearmementJours, boolean estActive) {

    public static final String PRIORITE_INVALIDE = "decision.regle.priorite-invalide";
    public static final String DELAI_INVALIDE = "decision.regle.delai-invalide";
    public static final int DELAI_MAXIMAL = 365;
    public static final int SUGGESTION_MAXIMALE = 500;
    /** Forme d'un code de priorité, reprise par le filtre des alertes (VM-26). */
    static final Pattern CODE_PRIORITE = Pattern.compile("^[A-Za-z0-9._-]{1,40}$");

    public ContenuRegle {
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(effetDu, "effetDu");
        Objects.requireNonNull(suggestion, "suggestion");
        verifierPriorite(priorite);
        verifierDelai(delaiRearmementJours);
    }

    /** @throws ValidationEchouee sur {@code priorite} si le code est absent ou mal formé */
    public static void verifierPriorite(String priorite) {
        if (priorite == null || !CODE_PRIORITE.matcher(priorite).matches()) {
            throw ValidationEchouee.surLeChamp("priorite", PRIORITE_INVALIDE);
        }
    }

    /** @throws ValidationEchouee sur {@code delaiRearmementJours} hors de 0 à {@value #DELAI_MAXIMAL} */
    public static void verifierDelai(int delai) {
        if (delai < 0 || delai > DELAI_MAXIMAL) {
            throw ValidationEchouee.surLeChamp("delaiRearmementJours", DELAI_INVALIDE);
        }
    }
}
