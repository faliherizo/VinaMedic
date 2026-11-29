package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.decision.application.port.ResumesAlertes;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;

import java.util.Objects;

/**
 * Sources composées par une liste de travail (ADR 0051) : séjours (parcours), entrées de la liste (suivi), alertes (decision), et les
 * modules désactivés du tenant (la famille d'un module désactivé n'est pas lue, comme la ligne du temps).
 */
public record SourcesListe(SejoursEnCours sejours, EntreeListeRepository entrees, ResumesAlertes alertes, ModulesInactifs modules) {

    public SourcesListe {
        Objects.requireNonNull(sejours, "sejours");
        Objects.requireNonNull(entrees, "entrees");
        Objects.requireNonNull(alertes, "alertes");
        Objects.requireNonNull(modules, "modules");
    }
}
