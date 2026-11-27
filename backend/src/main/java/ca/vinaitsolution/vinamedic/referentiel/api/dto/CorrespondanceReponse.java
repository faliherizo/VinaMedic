package ca.vinaitsolution.vinamedic.referentiel.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record CorrespondanceReponse(UUID id, UUID catalogueId, String systemeSource, String codeSource, UUID valeurId,
                                    String codeValeur, LocalDate effetDu, LocalDate effetAu, boolean estEnVigueur) {
}
