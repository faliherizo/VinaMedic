package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.time.LocalDate;
import java.util.List;

/** Une fenêtre : jours inclus, LOT, molécules par code. */
public record FenetreAntibiotiquesVue(LocalDate du, LocalDate au, long lot, List<MoleculeFenetreVue> molecules) {

    public FenetreAntibiotiquesVue {
        molecules = List.copyOf(molecules);
    }
}
