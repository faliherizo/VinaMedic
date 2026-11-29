package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.time.Instant;

/** Suivi d'un usager : responsable (nom affiché), est-ce moi, depuis quand, version (aussi en ETag) ; vides s'il n'est pas suivi. */
public record SuiviUsagerReponse(boolean estSuivi, String responsable, boolean estMoi, Instant depuis, Long version) {
}
