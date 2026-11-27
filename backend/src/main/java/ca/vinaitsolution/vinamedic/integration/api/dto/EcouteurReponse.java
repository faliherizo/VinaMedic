package ca.vinaitsolution.vinamedic.integration.api.dto;

import java.time.Instant;

/** Écouteur MLLP d'un connecteur (ST-15 règle 11) ; {@code dernierMessage} nul tant qu'aucun message n'a été reçu depuis le démarrage. */
public record EcouteurReponse(String connecteur, int port, boolean chiffre, boolean mutuel, boolean aLEcoute, int connexionsActives,
                              Instant dernierMessage) {
}
