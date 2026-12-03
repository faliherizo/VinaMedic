package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.DepotNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerDepotsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DepotVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

import java.util.List;

/** Dépôts du tenant (VM-13c) : liste paginée (récupération, suivi des échecs) et dépôts d'une note. */
public class ListerDepotsGestionnaire {

    private final DepotNoteLecture lecture;

    public ListerDepotsGestionnaire(DepotNoteLecture lecture) {
        this.lecture = lecture;
    }

    public Page<DepotVue> traiter(ListerDepotsRequete requete) {
        return lecture.lister(requete.locataire(), requete.criteres(), requete.pagination());
    }

    @LectureComposeeBornee(borne = "au plus une par version signée, ≤ 50 versions par note")
    public List<DepotVue> parNote(LocataireId locataire, NoteId note) {
        return lecture.parNote(locataire, note);
    }
}
