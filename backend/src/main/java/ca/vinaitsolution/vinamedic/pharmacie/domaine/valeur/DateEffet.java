package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;

/**
 * Date d'effet d'une saisie du référentiel (DDD, entrée ou sortie de surveillance), toujours rapportée au champ {@code effetDu}.
 * Une saisie ne réécrit jamais le passé (ADR 0041) : elle prend effet au plus tôt aujourd'hui, dans le fuseau du tenant.
 */
public record DateEffet(LocalDate valeur) {

    public static final String CHAMP = "effetDu";
    public static final String REQUISE = "commun.validation.requis";
    public static final String PASSEE = "pharmacie.date-effet.passee";

    public DateEffet {
        if (valeur == null) {
            throw ValidationEchouee.surLeChamp(CHAMP, REQUISE);
        }
    }

    /** @throws ValidationEchouee si la date manque ou précède aujourd'hui */
    public static DateEffet auPlusTotLe(LocalDate date, LocalDate aujourdhui) {
        DateEffet effet = new DateEffet(date);
        if (date.isBefore(aujourdhui)) {
            throw ValidationEchouee.surLeChamp(CHAMP, PASSEE);
        }
        return effet;
    }
}
