package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.util.List;

/** Valeurs proposées aux filtres : installations et leurs unités, molécules, classes ATC et voies du référentiel. */
public record DimensionsConsommationVue(List<InstallationDimensionVue> installations, List<MoleculeConsommationVue> molecules,
                                        List<String> classesAtc, List<String> voies) {

    public DimensionsConsommationVue {
        installations = List.copyOf(installations);
        molecules = List.copyOf(molecules);
        classesAtc = List.copyOf(classesAtc);
        voies = List.copyOf(voies);
    }
}
