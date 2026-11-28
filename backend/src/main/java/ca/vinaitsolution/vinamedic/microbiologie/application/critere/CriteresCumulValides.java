package ca.vinaitsolution.vinamedic.microbiologie.application.critere;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PeriodeAnalyse;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Filtres validés d'un antibiogramme cumulé : un ensemble vide ne filtre pas. */
public record CriteresCumulValides(PeriodeAnalyse periode, Set<UUID> installations, Set<UUID> unites, Set<UUID> typesSpecimen,
                           Set<UUID> organismes, Set<CodeAntimicrobien> antimicrobiens, Set<String> classesAtc) {

    public CriteresCumulValides {
        Objects.requireNonNull(periode, "periode");
        installations = Set.copyOf(installations);
        unites = Set.copyOf(unites);
        typesSpecimen = Set.copyOf(typesSpecimen);
        organismes = Set.copyOf(organismes);
        antimicrobiens = Set.copyOf(antimicrobiens);
        classesAtc = Set.copyOf(classesAtc);
    }
}
