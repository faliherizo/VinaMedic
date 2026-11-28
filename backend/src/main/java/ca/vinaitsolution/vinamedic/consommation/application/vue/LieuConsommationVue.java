package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Installation ou unité nommée par {@code organisation} ; code et nom vides si le lieu a été retiré de la structure. */
public record LieuConsommationVue(UUID id, Optional<String> code, Optional<String> nom) {
}
