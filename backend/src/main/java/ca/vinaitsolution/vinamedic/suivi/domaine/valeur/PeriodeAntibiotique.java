package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Période continue d'un antibiotique (molécule × voie) bornée à la fenêtre : premier et dernier jour visibles, et si la période
 * commence avant la fenêtre ou continue après ; jours administrés visibles.
 */
public record PeriodeAntibiotique(JourAdministre.Traitement traitement, LocalDate debut, LocalDate fin, Debordement debordement,
                                  List<JourAdministre> jours) {

    /** La période déborde-t-elle la fenêtre, avant ou après ? */
    public record Debordement(boolean commenceAvant, boolean continueApres) {
    }

    public PeriodeAntibiotique {
        Objects.requireNonNull(traitement, "traitement");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        Objects.requireNonNull(debordement, "debordement");
        jours = List.copyOf(jours);
        if (fin.isBefore(debut)) {
            throw new IllegalArgumentException("Période inversée");
        }
    }
}
