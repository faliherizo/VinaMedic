package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Mesure suivie publiée par {@code ResultatsPatient} (VM-08), en types neutres : résultat, analyse (valeur du catalogue désigné),
 * valeur reçue (comparateur compris) et son nombre, unité, statut de la version courante, prélèvement.
 */
public record MesurePublieeVue(UUID resultat, UUID analyse, String valeur, BigDecimal nombre, Optional<String> unite,
                               String statut, LocalDateTime preleveLe) {
}
