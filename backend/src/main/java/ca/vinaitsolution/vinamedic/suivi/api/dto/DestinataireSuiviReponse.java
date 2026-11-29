package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.UUID;

/** Personne à qui confier un suivi : identifiant du compte et nom affiché. */
public record DestinataireSuiviReponse(UUID id, String nom) {
}
