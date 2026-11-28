package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Mesure;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Colonne {@code mesures} (JSONB) d'une version de résultat (VM-08) : {@code [{"analyse", "valeur", "unite"}]}. Le convertisseur
 * est sans état modifiable (configuration figée à la construction), partagé par les conversions du mappeur.
 */
public final class MesuresJsonMappeur {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<MesureJson>> LISTE = new TypeReference<>() {
    };

    /** Forme stockée d'une mesure. */
    record MesureJson(UUID analyse, String valeur, String unite) {
    }

    private MesuresJsonMappeur() {
    }

    public static String ecrire(List<Mesure> mesures) {
        return JSON.writeValueAsString(mesures.stream()
                .map(mesure -> new MesureJson(mesure.analyse().valeur(), mesure.valeur().valeur(), mesure.unite().orElse(null)))
                .toList());
    }

    public static List<Mesure> lire(String json) {
        return JSON.readValue(json, LISTE).stream().map(mesure -> new Mesure(new ValeurRef(mesure.analyse()),
                new ValeurMesuree(mesure.valeur()), Optional.ofNullable(mesure.unite()))).toList();
    }
}
