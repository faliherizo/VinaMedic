package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.math.BigDecimal;

/**
 * Conformité d'une règle d'antibioprophylaxie sur la période : chirurgies jugées (conformes et non conformes), sans objet, et taux
 * de conformité en pourcentage au dixième (absent sans chirurgie jugée).
 */
public record ConformiteRegleReponse(RegleAlerteReponse regle, String strategie, int jugees, int conformes, int nonConformes,
                                     int sansObjet, BigDecimal tauxConformite) {
}
