package ca.vinaitsolution.vinamedic.decision.application.port;

import java.util.function.Supplier;

/**
 * Exécute un traitement de façon atomique : la saisie ou l'annulation d'un cas chirurgical et l'inscription de l'usager à la boîte
 * du dépistage (ADR 0048) sont validées ensemble ou pas du tout. Une exception annule toutes les écritures.
 */
public interface UniteDeTravail {

    <T> T executer(Supplier<T> traitement);
}
