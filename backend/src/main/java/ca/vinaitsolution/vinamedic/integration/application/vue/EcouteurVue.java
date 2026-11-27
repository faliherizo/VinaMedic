package ca.vinaitsolution.vinamedic.integration.application.vue;

import java.time.Instant;
import java.util.Optional;

/** Écouteur MLLP d'un connecteur (ST-15 règle 11) : port, chiffrement, état, connexions actives, dernier message reçu. */
public record EcouteurVue(String connecteur, int port, boolean estChiffre, boolean estMutuel, boolean estALEcoute, int connexionsActives,
                          Optional<Instant> dernierMessage) {
}
