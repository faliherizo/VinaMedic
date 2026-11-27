package ca.vinaitsolution.vinamedic.audit.application.port;

import ca.vinaitsolution.vinamedic.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinamedic.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Lectures du journal de configuration du tenant (MT-05, règles 4 et 5), toujours paginées. */
public interface JournalConfigurationLecture {

    /** Entrées filtrées, de la plus récente à la plus ancienne. */
    Page<EntreeJournalVue> lister(LocataireId locataire, CriteresJournal criteres, Pagination pagination);

    /** Versions d'un objet d'une famille, de la plus récente à la plus ancienne. */
    Page<EntreeJournalVue> versions(LocataireId locataire, String famille, String objet, Pagination pagination);

    Optional<EntreeJournalVue> version(LocataireId locataire, String famille, String objet, int version);

    /** La chaîne dans l'ordre des rangs, pour sa vérification. */
    Page<EntreeJournalVue> chaine(LocataireId locataire, Pagination pagination);
}
