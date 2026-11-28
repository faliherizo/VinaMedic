package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;

/**
 * Valeurs proposées aux filtres de l'antibiogramme cumulé (VM-14) : installations et unités du tenant, valeurs en vigueur des
 * catalogues de spécimens et d'organismes du laboratoire, antimicrobiens de l'antibiogramme (catalogue désigné, résolus au
 * référentiel) et leurs classes ATC distinctes.
 */
public record OptionsCumulVue(List<InstallationVue> installations, List<UniteVue> unites, List<ValeurCatalogueVue> typesSpecimen,
                              List<ValeurCatalogueVue> organismes, List<AntimicrobienPublieVue> antimicrobiens,
                              List<String> classesAtc) {

    public OptionsCumulVue {
        installations = List.copyOf(installations);
        unites = List.copyOf(unites);
        typesSpecimen = List.copyOf(typesSpecimen);
        organismes = List.copyOf(organismes);
        antimicrobiens = List.copyOf(antimicrobiens);
        classesAtc = List.copyOf(classesAtc);
    }
}
