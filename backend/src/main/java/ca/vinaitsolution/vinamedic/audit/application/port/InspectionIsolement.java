package ca.vinaitsolution.vinamedic.audit.application.port;

import ca.vinaitsolution.vinamedic.audit.application.vue.TableIsolementVue;
import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;

import java.util.List;

/** Faits d'isolement lus dans le catalogue de la base (MT-09 c, règle 2) : tables portant {@code locataire_id}, rôle applicatif. */
public interface InspectionIsolement {

    @ReferentielBorne
    List<TableIsolementVue> tables();

    boolean roleContourneLaRls();
}
