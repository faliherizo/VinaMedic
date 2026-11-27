package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresSejours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;
import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;

import java.util.List;

public interface SejourLecture {

    /** Séjours d'un patient, du plus récent au plus ancien (les {@value ReferentielBorne#MAXIMUM} derniers). */
    @ReferentielBorne
    List<SejourVue> sejoursDe(LocataireId locataire, PatientRef patient);

    /** ST-16 a : séjours d'une installation selon les critères, page demandée. */
    Page<SejourListeVue> sejours(LocataireId locataire, CriteresSejours criteres);
}
