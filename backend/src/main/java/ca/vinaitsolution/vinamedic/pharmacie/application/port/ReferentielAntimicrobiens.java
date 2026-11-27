package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Port publié du référentiel des antimicrobiens (VM-01), lu par {@code consommation} (DDD en vigueur à la date d'une
 * administration) et {@code decision} (molécule sous surveillance à une date, EF-24). Entrées en types neutres ; un code ou une
 * voie mal formés valent « inconnu » : le port ne renvoie jamais d'erreur de saisie au module appelant.
 */
public interface ReferentielAntimicrobiens {

    Optional<AntimicrobienPublieVue> parCode(LocataireId locataire, String code);

    /** DDD de la voie en vigueur ce jour-là ; vide si l'antimicrobien, la voie ou une DDD antérieure manquent. */
    Optional<DddVue> dddEnVigueur(LocataireId locataire, String code, String voie, LocalDate jour);

    /** {@code false} pour un code inconnu : une molécule absente du référentiel n'est pas surveillée. */
    boolean estSousSurveillance(LocataireId locataire, String code, LocalDate jour);
}
