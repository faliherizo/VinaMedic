package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.util.Map;
import java.util.Optional;

/** Antimicrobien tel que l'affiche la consommation : code, abréviation, libellés par langue, classe ATC (niveau 4). */
public record MoleculeConsommationVue(String code, Optional<String> abreviation, Map<String, String> libelles,
                                      Optional<String> classeAtc) {

    public MoleculeConsommationVue {
        libelles = Map.copyOf(libelles);
    }
}
