package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.util.List;
import java.util.Map;

/** Antimicrobien publié au calcul de la consommation : code, abréviation, libellés, code et classe ATC, DDD datées par voie. */
public record AntimicrobienDddVue(String code, String abreviation, Map<String, String> libelles, String codeAtc, String classeAtc,
                                  List<DddVue> ddd) {

    public AntimicrobienDddVue {
        libelles = Map.copyOf(libelles);
        ddd = List.copyOf(ddd);
    }
}
