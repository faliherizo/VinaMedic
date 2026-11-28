package ca.vinaitsolution.vinamedic.microbiologie.application.critere;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Filtres d'un antibiogramme cumulé tels que demandés (EF-04 : chacun facultatif, à valeurs multiples), avant validation : période,
 * installations, unités, types de spécimen, organismes (valeurs de catalogue), codes d'antimicrobien et classes ATC.
 */
public record CriteresCumul(Optional<LocalDate> du, Optional<LocalDate> au, List<UUID> installations, List<UUID> unites,
                           List<UUID> typesSpecimen, List<UUID> organismes, List<String> antimicrobiens, List<String> classesAtc) {

    public CriteresCumul {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        installations = List.copyOf(installations);
        unites = List.copyOf(unites);
        typesSpecimen = List.copyOf(typesSpecimen);
        organismes = List.copyOf(organismes);
        antimicrobiens = List.copyOf(antimicrobiens);
        classesAtc = List.copyOf(classesAtc);
    }
}
