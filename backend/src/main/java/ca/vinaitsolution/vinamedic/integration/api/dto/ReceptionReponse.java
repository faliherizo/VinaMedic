package ca.vinaitsolution.vinamedic.integration.api.dto;

/** Accusé de réception : le statut, le motif d'exception éventuel et si le message était un doublon. */
public record ReceptionReponse(String statut, String motif, boolean doublon) {
}
