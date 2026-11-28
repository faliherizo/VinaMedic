package ca.vinaitsolution.vinamedic.decision.domaine.service;

import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Traitements en cours d'un usager : par molécule, nombre de jours consécutifs d'administration se terminant au dernier jour
 * administré, pourvu que ce jour soit hier ou le jour de l'évaluation (sinon le traitement est terminé). Un jour sans
 * administration interrompt le traitement.
 */
public final class TraitementsEnCours {

    /** Molécule et durée de son traitement en cours, en jours. */
    public record Traitement(String molecule, int jours) {
    }

    private TraitementsEnCours() {
    }

    /** Traitement en cours le plus long parmi ces prises (à durée égale, la molécule de plus petit code), s'il y en a un. */
    public static Optional<Traitement> plusLong(List<Prise> prises, LocalDate jourEvaluation) {
        return prises.stream().collect(Collectors.groupingBy(Prise::molecule, Collectors.mapping(Prise::jour, Collectors.toList())))
                .entrySet().stream()
                .flatMap(molecule -> duree(molecule.getValue(), jourEvaluation)
                        .map(jours -> new Traitement(molecule.getKey(), jours)).stream())
                .max(Comparator.comparingInt(Traitement::jours).thenComparing(Traitement::molecule, Comparator.reverseOrder()));
    }

    static Optional<Integer> duree(Collection<LocalDate> joursAdministres, LocalDate jourEvaluation) {
        TreeSet<LocalDate> jours = new TreeSet<>(joursAdministres);
        LocalDate dernier = jours.floor(jourEvaluation);
        if (dernier == null || dernier.isBefore(jourEvaluation.minusDays(1))) {
            return Optional.empty();
        }
        int duree = 1;
        while (jours.contains(dernier.minusDays(duree))) {
            duree++;
        }
        return Optional.of(duree);
    }
}
