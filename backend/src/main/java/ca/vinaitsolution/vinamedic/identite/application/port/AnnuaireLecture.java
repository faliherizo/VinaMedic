package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.critere.CriteresJournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.vue.CorrespondanceGroupeVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.PlageReseauVue;

/** Lectures paginées de l'administration de l'annuaire, des plages internes et du journal des accès. */
public interface AnnuaireLecture {

    Page<CorrespondanceGroupeVue> correspondances(LocataireId locataire, Pagination pagination);

    Page<PlageReseauVue> plages(LocataireId locataire, Pagination pagination);

    /** Journal des accès filtré (VM-21), du plus récent au plus ancien. */
    Page<EntreeJournalAccesVue> journal(LocataireId locataire, CriteresJournalAcces criteres, Pagination pagination);
}
