package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;

import java.util.List;

/** Catalogue des types de document du tenant, désigné pour le rôle {@value #ROLE} (EF-16 : code imprimé avec son code à barres). */
public interface TypesDocuments {

    String ROLE = "intervention.types-documents";

    boolean estDesigne(LocataireId locataire);

    @ReferentielBorne
    List<ValeurInterventionVue> valeurs(LocataireId locataire);
}
