package ca.vinaitsolution.vinamedic.decision.application.port;

import java.util.Set;

/**
 * Permissions effectives de la personne de la requête en cours, résolues côté serveur (MT-07, ADR 0007). Le module decision en
 * tire seul ses décisions d'autorisation hors de ses routes HTTP : clore une alerte depuis une intervention exige
 * {@link #TRAITER_ALERTES} (VM-12, ADR 0052).
 */
public interface PermissionsPersonne {

    /** Permission de faire passer une alerte d'un état à un autre, quel que soit le module appelant. */
    String TRAITER_ALERTES = "decision.alertes.traiter";

    Set<String> permissions();
}
