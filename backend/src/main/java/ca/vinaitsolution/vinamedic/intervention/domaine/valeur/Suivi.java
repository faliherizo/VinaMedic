package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Suivi daté (EF-13) : jour du suivi, commentaire, résultat obtenu le cas échéant (catalogue). */
public record Suivi(LocalDate date, Texte commentaire, Optional<CodeValeur> resultat) {

    public static final String DATE_INVALIDE = "intervention.suivi.date-invalide";

    public Suivi {
        Objects.requireNonNull(commentaire, "commentaire");
        Objects.requireNonNull(resultat, "resultat");
        if (date == null) {
            throw ValidationEchouee.surLeChamp("date", DATE_INVALIDE);
        }
    }
}
