package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.time.LocalDate;

/** Date de l'épisode et durées des fenêtres « avant » et « pendant » (EF-26), en types neutres. */
public record FenetreInfectionVue(LocalDate episodeLe, int joursAvant, int joursPendant) {
}
