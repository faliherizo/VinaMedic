package ca.vinaitsolution.vinamedic.decision.application.mappeur;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Cas chirurgicaux lus rendus présentables : nom affiché de l'auteur de la saisie (jamais son sujet), libellés du type. */
public final class ChirurgiesMappeur {

    private ChirurgiesMappeur() {
    }

    public static Map<String, Map<String, String>> libelles(List<TypeChirurgieVue> types) {
        return types.stream().collect(Collectors.toMap(TypeChirurgieVue::code, TypeChirurgieVue::libelles,
                (premier, second) -> premier));
    }

    public static Function<ChirurgieVue, ChirurgieVue> nommer(LocataireId locataire, AnnuaireAuteurs annuaire,
                                                              Map<String, Map<String, String>> libelles) {
        return vue -> vue.nommee(vue.saisiePar().flatMap(sujet -> annuaire.nomAffiche(locataire, new Acteur(sujet))),
                libelles.getOrDefault(vue.typeChirurgie(), Map.of()));
    }
}
