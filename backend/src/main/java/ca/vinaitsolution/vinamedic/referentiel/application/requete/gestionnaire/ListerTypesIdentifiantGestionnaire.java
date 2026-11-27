package ca.vinaitsolution.vinamedic.referentiel.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinamedic.referentiel.application.requete.ListerTypesIdentifiantRequete;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.TypeIdentifiantVue;

import java.util.List;

public class ListerTypesIdentifiantGestionnaire {

    private final TypeIdentifiantLecture types;

    public ListerTypesIdentifiantGestionnaire(TypeIdentifiantLecture types) {
        this.types = types;
    }

    @ReferentielBorne
    public List<TypeIdentifiantVue> traiter(ListerTypesIdentifiantRequete requete) {
        return types.lister(requete.locataire(), requete.actifsSeulement());
    }
}
