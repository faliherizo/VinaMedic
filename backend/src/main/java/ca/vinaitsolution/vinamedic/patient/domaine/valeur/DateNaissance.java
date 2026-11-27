package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;

/** Date de naissance, jamais dans le futur ; « aujourd'hui » est fourni par l'horloge injectée. */
public record DateNaissance(LocalDate valeur) {

    static final String FUTURE = "patient.date-naissance.future";
    static final String REQUISE = "patient.date-naissance.requise";

    public DateNaissance {
        Objects.requireNonNull(valeur, "valeur");
    }

    public static DateNaissance au(LocalDate valeur, LocalDate aujourdhui) {
        if (valeur == null) {
            throw ValidationEchouee.surLeChamp("dateNaissance", REQUISE);
        }
        if (valeur.isAfter(aujourdhui)) {
            throw ValidationEchouee.surLeChamp("dateNaissance", FUTURE);
        }
        return new DateNaissance(valeur);
    }
}
