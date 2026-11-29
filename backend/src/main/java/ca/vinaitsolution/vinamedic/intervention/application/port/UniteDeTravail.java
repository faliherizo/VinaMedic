package ca.vinaitsolution.vinamedic.intervention.application.port;

import java.util.function.Supplier;

/**
 * Exécute un traitement de façon atomique (ADR 0012) : alerte close « traitée » (module decision), intervention ajoutée et piste
 * d'audit forment un tout ; si le traitement lève une exception, aucune de ses écritures n'est conservée.
 */
public interface UniteDeTravail {

    <T> T executer(Supplier<T> traitement);
}
