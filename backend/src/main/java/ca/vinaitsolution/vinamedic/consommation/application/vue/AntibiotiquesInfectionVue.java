package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.time.LocalDate;

/** Antibiotiques reçus avant l'épisode infectieux et pendant son traitement (EF-26). */
public record AntibiotiquesInfectionVue(LocalDate episodeLe, int joursAvant, int joursPendant, FenetreAntibiotiquesVue avant,
                                        FenetreAntibiotiquesVue pendant) {
}
