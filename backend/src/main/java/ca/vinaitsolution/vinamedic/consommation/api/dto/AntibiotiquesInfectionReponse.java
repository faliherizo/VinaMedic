package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.time.LocalDate;

/** Antibiotiques reçus avant l'épisode infectieux et pendant son traitement (EF-26). */
public record AntibiotiquesInfectionReponse(LocalDate episodeLe, int joursAvant, int joursPendant,
                                            FenetreAntibiotiquesReponse avant, FenetreAntibiotiquesReponse pendant) {
}
