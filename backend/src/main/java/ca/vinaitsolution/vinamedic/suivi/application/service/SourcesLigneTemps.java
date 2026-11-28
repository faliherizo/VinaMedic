package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursPatient;

import java.util.Objects;

/**
 * Familles composées par la ligne du temps (VM-08, ADR 0049) : séjours (parcours), antibiotiques (pharmacie), cultures et analyses
 * (laboratoire, microbiologie), et les modules que le tenant a désactivés (une famille d'un module désactivé n'est pas lue).
 */
public record SourcesLigneTemps(SejoursPatient sejours, CompositionAntibiotiques antibiotiques, CompositionResultats resultats,
                                ModulesInactifs modules) {

    public SourcesLigneTemps {
        Objects.requireNonNull(sejours, "sejours");
        Objects.requireNonNull(antibiotiques, "antibiotiques");
        Objects.requireNonNull(resultats, "resultats");
        Objects.requireNonNull(modules, "modules");
    }
}
