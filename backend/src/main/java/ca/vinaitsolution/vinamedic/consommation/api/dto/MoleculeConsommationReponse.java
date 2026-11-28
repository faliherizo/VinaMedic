package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.util.Map;

/** Antimicrobien : code, abréviation, libellés par langue (fr-CA, en-CA), classe ATC. */
public record MoleculeConsommationReponse(String code, String abreviation, Map<String, String> libelles, String classeAtc) {
}
