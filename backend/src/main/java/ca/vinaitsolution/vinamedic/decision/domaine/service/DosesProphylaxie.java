package ca.vinaitsolution.vinamedic.decision.domaine.service;

import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Doses d'une chirurgie (EF-28, ADR 0051), parmi les prises déjà ciblées par la règle : doses d'<em>induction</em>, administrées
 * entre {@value #HEURES_EXAMINEES_AVANT_INCISION} h avant l'incision et la fin de la chirurgie, puis doses <em>postopératoires</em>,
 * après la fin et avant l'examen de la chirurgie suivante du même usager. La borne de {@value #HEURES_EXAMINEES_AVANT_INCISION} h
 * n'est pas un seuil clinique (le moment se juge par le paramètre {@code minutesAvantMax}) : elle sépare la prophylaxie d'un
 * traitement plus ancien.
 */
public final class DosesProphylaxie {

    public static final int HEURES_EXAMINEES_AVANT_INCISION = 24;

    /** Doses de la chirurgie, chacune par heure d'administration croissante. */
    public record Doses(List<Prise> induction, List<Prise> postoperatoires) {

        public Doses {
            induction = List.copyOf(induction);
            postoperatoires = List.copyOf(postoperatoires);
        }
    }

    private DosesProphylaxie() {
    }

    /** {@code actes} : toutes les chirurgies de l'usager, pour borner les doses de celle-ci à l'examen de la suivante. */
    public static Doses de(ActeChirurgical acte, List<ActeChirurgical> actes, List<Prise> prises) {
        Objects.requireNonNull(acte, "acte");
        LocalDateTime debut = debutExamen(acte);
        LocalDateTime finExamen = actes.stream().filter(autre -> autre.incisionLe().isAfter(acte.incisionLe()))
                .map(DosesProphylaxie::debutExamen).min(Comparator.naturalOrder()).orElse(LocalDateTime.MAX);
        List<Prise> triees = prises.stream().sorted(Comparator.comparing(Prise::administreeLe)).toList();
        List<Prise> induction = triees.stream().filter(prise -> !prise.administreeLe().isBefore(debut)
                && !prise.administreeLe().isAfter(acte.finLe())).toList();
        List<Prise> postoperatoires = triees.stream().filter(prise -> prise.administreeLe().isAfter(acte.finLe())
                && prise.administreeLe().isBefore(finExamen)).toList();
        return new Doses(induction, postoperatoires);
    }

    private static LocalDateTime debutExamen(ActeChirurgical acte) {
        return acte.incisionLe().minusHours(HEURES_EXAMINEES_AVANT_INCISION);
    }
}
