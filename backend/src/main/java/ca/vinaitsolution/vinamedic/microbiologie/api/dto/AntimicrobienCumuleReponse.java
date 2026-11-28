package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.Map;

/** Colonne d'un antibiogramme cumulé, ou antimicrobien proposé au filtre : référentiel VM-01 (abréviation et classe ATC en vigueur). */
public record AntimicrobienCumuleReponse(String code, String abreviation, Map<String, String> libelles, String classeAtc) {
}
