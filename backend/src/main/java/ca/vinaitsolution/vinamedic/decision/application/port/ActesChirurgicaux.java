package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.LotCasChirurgicauxVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.List;

/**
 * Chirurgies non annulées lues par le dépistage et par la conformité (VM-11, ADR 0051) : aujourd'hui les cas saisis ; demain, par
 * la même commande, ceux d'un connecteur de bloc opératoire. Lectures bornées.
 */
public interface ActesChirurgicaux {

    /** Au plus ce nombre de chirurgies par usager dans le contexte du dépistage (les plus récentes). */
    int ACTES_MAXIMUM = 100;

    /** Chirurgies de l'usager dont l'incision tombe entre {@code du} et {@code au} inclus, au plus {@value #ACTES_MAXIMUM}. */
    List<ActeChirurgical> recents(LocataireId locataire, PatientRef patient, LocalDate du, LocalDate au);

    /**
     * Chirurgies du tenant dont l'incision tombe entre {@code du} et {@code au} inclus, par incision croissante ; au plus
     * {@code limite}, et {@code depasse} si la période en compte davantage.
     */
    LotCasChirurgicauxVue dansLaPeriode(LocataireId locataire, LocalDate du, LocalDate au, int limite);
}
