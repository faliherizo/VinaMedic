package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Ce que le dépistage sait d'un usager le jour de l'évaluation : prises des seules molécules sous surveillance ce jour-là (EF-24),
 * antibiogrammes récents (version courante), chirurgies récentes non annulées (VM-11) et mesures suivies récentes, valeur numérique
 * seulement (VM-17). Une prise est <em>courante</em> si elle date d'hier ou d'aujourd'hui.
 */
public record ContexteUsager(PatientRef patient, LocalDate jour, List<Prise> prises, List<ResultatAntibiogramme> antibiogrammes,
                             List<ActeChirurgical> actes, List<MesureSuivie> mesures) {

    public ContexteUsager {
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(jour, "jour");
        prises = List.copyOf(prises);
        antibiogrammes = List.copyOf(antibiogrammes);
        actes = List.copyOf(actes);
        mesures = List.copyOf(mesures);
    }

    /** Contexte sans chirurgie (stratégies qui ne lisent que les prises et les antibiogrammes). */
    public ContexteUsager(PatientRef patient, LocalDate jour, List<Prise> prises, List<ResultatAntibiogramme> antibiogrammes) {
        this(patient, jour, prises, antibiogrammes, List.of(), List.of());
    }

    public List<Prise> prisesVisees(Cible cible) {
        return prises.stream().filter(cible::vise).toList();
    }

    public boolean estCourante(Prise prise) {
        return !prise.jour().isBefore(jour.minusDays(1)) && !prise.jour().isAfter(jour);
    }
}
