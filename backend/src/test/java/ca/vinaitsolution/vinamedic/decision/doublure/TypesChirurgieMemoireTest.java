package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;

/** Contrat des types de chirurgie contre la doublure. */
class TypesChirurgieMemoireTest implements TypesChirurgieContrat {

    @Override
    public TypesChirurgie designes(LocataireId locataire) {
        return TypesChirurgieMemoire.de("ORTHO-PTH", "COLORECTALE");
    }

    @Override
    public TypesChirurgie nonDesignes(LocataireId locataire) {
        return TypesChirurgieMemoire.de();
    }
}
