package ca.vinaitsolution.vinamedic.integration.application.vue;

import java.util.Optional;

/** Issue de la réception : statut, motif d'exception éventuel, et si le message était un doublon déjà traité. */
public record ReceptionVue(String statut, Optional<String> motif, boolean estDoublon) {
}
