package ca.vinaitsolution.vinamedic.integration.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.MessageVue;

import java.util.List;

public interface IntegrationLecture {

    @ReferentielBorne
    List<ConnecteurVue> connecteurs(LocataireId locataire);

    /** Messages en exception, du plus récent au plus ancien (UI-23). */
    Page<MessageVue> exceptions(LocataireId locataire, Pagination pagination);
}
