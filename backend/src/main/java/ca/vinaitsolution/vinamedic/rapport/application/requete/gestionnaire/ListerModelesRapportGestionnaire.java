package ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.application.port.ModeleRapportLecture;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;

import java.util.List;

/** Modèles de rapport du tenant, par code (au plus 200). */
public class ListerModelesRapportGestionnaire {

    private final ModeleRapportLecture lecture;

    public ListerModelesRapportGestionnaire(ModeleRapportLecture lecture) {
        this.lecture = lecture;
    }

    @ReferentielBorne
    public List<ModeleRapportVue> traiter(LocataireId locataire) {
        return lecture.lister(locataire);
    }
}
