package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.math.BigDecimal;

/** Paramètre déclaré par une stratégie : nom, forme ({@code ENTIER|DECIMAL|CODE|CODES|MOLECULES}), obligatoire, bornes incluses. */
public record ParametreStrategieReponse(String nom, String type, boolean estObligatoire, BigDecimal minimum, BigDecimal maximum) {
}
