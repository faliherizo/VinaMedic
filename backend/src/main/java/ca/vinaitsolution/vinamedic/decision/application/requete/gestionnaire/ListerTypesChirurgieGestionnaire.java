package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerTypesChirurgieRequete;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;

import java.util.List;

/** Types de chirurgie en vigueur du tenant (catalogue désigné), pour la saisie d'un cas et la rédaction d'une règle. */
public class ListerTypesChirurgieGestionnaire {

    private final TypesChirurgie types;

    public ListerTypesChirurgieGestionnaire(TypesChirurgie types) {
        this.types = types;
    }

    @ReferentielBorne
    public List<TypeChirurgieVue> traiter(ListerTypesChirurgieRequete requete) {
        return types.types(requete.locataire());
    }
}
