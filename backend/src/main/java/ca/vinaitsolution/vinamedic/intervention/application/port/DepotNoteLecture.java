package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresDepots;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DepotVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

import java.util.List;

/** Lectures des dépôts (VM-13c), dans le tenant. */
public interface DepotNoteLecture {

    /** Dépôts filtrés, les plus anciens d'abord (ordre de récupération). */
    Page<DepotVue> lister(LocataireId locataire, CriteresDepots criteres, Pagination pagination);

    /** Dépôts d'une note, par version déposée (au plus une par version signée, au plus 50). */
    @LectureComposeeBornee(borne = "au plus une par version signée, ≤ 50 versions par note")
    List<DepotVue> parNote(LocataireId locataire, NoteId note);
}
