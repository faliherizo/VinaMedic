package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.Map;

/** Échelon de l'échelle de priorité du tenant : code, rang (1 = la plus urgente) et libellés. */
public record PrioriteAlerteReponse(String code, int rang, Map<String, String> libelles) {
}
