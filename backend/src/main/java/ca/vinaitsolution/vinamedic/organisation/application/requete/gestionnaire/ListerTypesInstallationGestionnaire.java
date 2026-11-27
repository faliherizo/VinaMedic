package ca.vinaitsolution.vinamedic.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.organisation.application.port.TypesInstallation;
import ca.vinaitsolution.vinamedic.organisation.application.requete.ListerTypesInstallationRequete;
import ca.vinaitsolution.vinamedic.organisation.application.vue.TypeInstallationVue;

import java.util.List;

/** Types d'installation du tenant (catalogue qu'il a désigné), historique compris ; aucun si rien n'est désigné. */
public class ListerTypesInstallationGestionnaire {

    private final TypesInstallation types;

    public ListerTypesInstallationGestionnaire(TypesInstallation types) {
        this.types = types;
    }

    @ReferentielBorne
    public List<TypeInstallationVue> traiter(ListerTypesInstallationRequete requete) {
        return types.types(requete.locataire());
    }
}
