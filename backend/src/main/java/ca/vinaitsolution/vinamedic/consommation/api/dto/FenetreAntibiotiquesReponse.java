package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Une fenêtre, jours inclus : LOT et molécules reçues. */
public record FenetreAntibiotiquesReponse(LocalDate du, LocalDate au, long lot, List<MoleculeFenetreReponse> molecules) {
}
