package ca.vinaitsolution.vinamedic.decision.api.dto;

/** Priorité d'une alerte : code de l'échelle du tenant et rang (1 = la plus urgente) ; le libellé vient de l'échelle. */
public record RangPrioriteReponse(String code, int rang) {
}
