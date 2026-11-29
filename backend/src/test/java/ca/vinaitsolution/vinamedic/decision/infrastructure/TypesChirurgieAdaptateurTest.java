package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.doublure.TypesChirurgieContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des types de chirurgie contre l'adaptateur du référentiel (catalogue désigné), sur PostgreSQL réel. */
class TypesChirurgieAdaptateurTest extends IntegrationPostgres implements TypesChirurgieContrat {

    @Autowired
    private TypesChirurgie types;

    @Override
    public TypesChirurgie designes(LocataireId locataire) {
        new DonneesCliniquesEssai(locataire.valeur()).typesChirurgie("ORTHO-PTH", "COLORECTALE");
        return types;
    }

    @Override
    public TypesChirurgie nonDesignes(LocataireId locataire) {
        return types;
    }
}
