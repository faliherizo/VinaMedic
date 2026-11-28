package ca.vinaitsolution.vinamedic.consommation.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;

/**
 * Lectures des conversions d'unités du tenant (CQRS, ADR 0003) : liste paginée de l'écran et table lue par le calcul. Un tenant en
 * compte au plus {@value #MAXIMUM} (la définition d'une conversion de plus est refusée) : la table est un référentiel borné.
 */
public interface ConversionUniteLecture {

    int MAXIMUM = ReferentielBorne.MAXIMUM;

    /** Triées par unité source puis cible. */
    Page<ConversionUniteVue> lister(LocataireId locataire, Pagination pagination);

    /** Toutes les conversions du tenant, telles que le calcul les lit. */
    @ReferentielBorne
    TableConversions table(LocataireId locataire);
}
