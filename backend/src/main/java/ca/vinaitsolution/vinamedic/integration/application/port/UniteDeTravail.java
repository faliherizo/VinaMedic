package ca.vinaitsolution.vinamedic.integration.application.port;

import java.util.function.Supplier;

/**
 * Exécute un traitement de façon atomique : s'il lève une exception, aucune de ses écritures (patient inscrit, séjour admis)
 * n'est conservée. Le traitement d'un message touche plusieurs modules ; seule sa trace est écrite hors de cette unité.
 */
public interface UniteDeTravail {

    <T> T executer(Supplier<T> traitement);
}
