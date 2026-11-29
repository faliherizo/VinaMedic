package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.UUID;

/** Destinataire du suivi (identifiant de compte) ; facultatif à la prise en charge (soi-même), exigé au transfert. */
public record DestinataireSuiviDemande(UUID destinataireId) {
}
