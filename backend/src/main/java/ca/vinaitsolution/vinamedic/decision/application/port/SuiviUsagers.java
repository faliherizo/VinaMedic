package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.List;

/**
 * Usagers suivis par le dépistage (ADR 0048) : chaque événement évalué inscrit l'usager et le jour de la donnée reçue (le plus
 * récent l'emporte) ; le passage quotidien réévalue ceux dont la dernière donnée est assez récente.
 */
public interface SuiviUsagers {

    int REEVALUATIONS_MAXIMUM = 2000;

    void suivre(LocataireId locataire, PatientRef patient, LocalDate jourDonnee);

    /** Usagers dont la dernière donnée date de {@code depuis} ou plus tard, au plus {@code limite}. */
    List<PatientRef> aReevaluer(LocataireId locataire, LocalDate depuis, int limite);
}
