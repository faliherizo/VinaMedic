package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ModeleNoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;

import java.util.List;
import java.util.Optional;

/** Lecture des modèles de note du tenant (au plus 200), par code. */
public interface ModeleNoteLecture {

    @ReferentielBorne
    List<ModeleNoteVue> lister(LocataireId locataire);

    Optional<ModeleNoteVue> parId(LocataireId locataire, ModeleNoteId id);
}
