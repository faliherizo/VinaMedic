package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Case organisme × antimicrobien : premiers isolats testés par interprétation retenue ; % S au centième, absent (null) quand la case
 * est sous le seuil minimal ({@code sousSeuil}).
 */
public record CaseCumuleeReponse(UUID organismeId, String antimicrobien, int testes, int sensibles, int intermediaires,
                                 int resistants, BigDecimal pourcentageSensible, boolean sousSeuil) {
}
