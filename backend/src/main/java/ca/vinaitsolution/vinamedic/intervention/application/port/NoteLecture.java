package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

import java.util.List;
import java.util.Optional;

/** Lecture des notes : celles d'une intervention (au plus 20, de la plus récente à la plus ancienne), ou une note détaillée. */
public interface NoteLecture {

    @ReferentielBorne
    List<NoteResumeVue> parIntervention(LocataireId locataire, InterventionId intervention);

    Optional<NoteVue> parId(LocataireId locataire, NoteId id);
}
