package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Doublure des types de chirurgie : les codes donnés, dans leur ordre, libellé fr-CA = code ; vide si aucun. */
public record TypesChirurgieMemoire(List<String> codes) implements TypesChirurgie {

    public static TypesChirurgieMemoire de(String... codes) {
        return new TypesChirurgieMemoire(Arrays.asList(codes));
    }

    @Override
    public List<TypeChirurgieVue> types(LocataireId locataire) {
        return codes.stream().map(code -> new TypeChirurgieVue(code, Map.of("fr-CA", code))).toList();
    }
}
