package ca.vinaitsolution.vinamedic.suivi.application.port;

import java.util.function.Supplier;

/**
 * Exécute un traitement de façon atomique (ADR 0012) : l'écriture d'un suivi et sa journalisation au journal chaîné ({@code audit})
 * réussissent ou échouent ensemble.
 */
public interface UniteDeTravail {

    <T> T executer(Supplier<T> traitement);
}
