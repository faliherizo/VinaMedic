package ca.vinaitsolution.vinamedic.rapport.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;

import java.util.List;

/** Lecture des modèles de rapport du tenant (au plus 200), par code. */
public interface ModeleRapportLecture {

    @ReferentielBorne
    List<ModeleRapportVue> lister(LocataireId locataire);
}
