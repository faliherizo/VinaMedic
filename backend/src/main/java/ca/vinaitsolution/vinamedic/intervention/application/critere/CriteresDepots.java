package ca.vinaitsolution.vinamedic.intervention.application.critere;

import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StatutDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;

import java.util.Objects;
import java.util.Optional;

/** Filtres de la liste des dépôts (VM-13c) : statut, stratégie ; vides : tous. */
public record CriteresDepots(Optional<StatutDepotDossier> statut, Optional<StrategieDepotDossier> strategie) {

    public CriteresDepots {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(strategie, "strategie");
    }
}
