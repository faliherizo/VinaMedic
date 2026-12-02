package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Périmètre demandé d'un antibiogramme cumulé, tel qu'un fichier exporté le rappelle (VM-14b) : installations, unités, types de
 * spécimen et organismes nommés par leurs libellés en vigueur (à défaut, leur identifiant), codes d'antimicrobien et classes ATC.
 * Une liste vide : aucun filtre.
 */
public record PerimetreCumulVue(List<ValeurNommee> installations, List<ValeurNommee> unites, List<ValeurNommee> typesSpecimen,
                                List<ValeurNommee> organismes, List<String> antimicrobiens, List<String> classesAtc) {

    /** Valeur filtrée : son code (ou identifiant) et ses libellés par langue. */
    public record ValeurNommee(String code, Map<String, String> libelles) {

        public ValeurNommee {
            Objects.requireNonNull(code, "code");
            libelles = Map.copyOf(libelles);
        }
    }

    public PerimetreCumulVue {
        installations = List.copyOf(installations);
        unites = List.copyOf(unites);
        typesSpecimen = List.copyOf(typesSpecimen);
        organismes = List.copyOf(organismes);
        antimicrobiens = List.copyOf(antimicrobiens);
        classesAtc = List.copyOf(classesAtc);
    }
}
