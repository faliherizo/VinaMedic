package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.TypesDocuments;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;

import java.util.List;

/**
 * Types de document proposés à la saisie d'un modèle de note (VM-13b, EF-14) : valeurs du catalogue que le tenant désigne, par ordre
 * puis code, en vigueur ou non (un modèle existant peut porter une valeur retirée) ; aucun catalogue désigné : liste vide.
 */
public class ListerTypesDocumentsGestionnaire {

    private final TypesDocuments typesDocuments;

    public ListerTypesDocumentsGestionnaire(TypesDocuments typesDocuments) {
        this.typesDocuments = typesDocuments;
    }

    @ReferentielBorne
    public List<ValeurInterventionVue> traiter(LocataireId locataire) {
        return typesDocuments.valeurs(locataire);
    }
}
