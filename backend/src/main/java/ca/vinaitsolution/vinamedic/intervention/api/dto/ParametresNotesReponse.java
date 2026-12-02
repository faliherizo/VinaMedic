package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.UUID;

/** Paramètres des notes : type d'identifiant imprimé comme NAM (vide : aucun). */
public record ParametresNotesReponse(UUID typeAssuranceMaladie) {
}
