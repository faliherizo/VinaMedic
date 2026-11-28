package ca.vinaitsolution.vinamedic.consommation.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;

/** Conversions d'unités du tenant, triées par unité source puis cible (CQRS : vue de lecture). */
public interface ConversionUniteLecture {

    Page<ConversionUniteVue> lister(LocataireId locataire, Pagination pagination);
}
