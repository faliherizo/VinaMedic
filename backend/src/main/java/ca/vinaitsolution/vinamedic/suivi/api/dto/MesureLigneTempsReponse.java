package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Mesure de la version courante d'un résultat : valeur reçue (comparateur compris), nombre, unité (null si absente), statut,
 * prélèvement et son jour.
 */
public record MesureLigneTempsReponse(UUID resultatId, LocalDateTime preleveLe, LocalDate jour, String valeur, BigDecimal nombre,
                                      String unite, String statut) {
}
