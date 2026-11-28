package ca.vinaitsolution.vinamedic.consommation.domaine.service;

import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Lieu;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Presence;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Attribue une administration à l'unité du mouvement de l'usager en cours à l'instant de l'administration (CDC/NHSN : lieu de
 * l'administration), dans le séjour transmis par la pharmacie s'il l'est, sinon dans tout séjour de l'usager.
 */
public final class AttributionDoses {

    private final Map<UUID, List<Presence>> parPatient;

    public AttributionDoses(List<Presence> presences) {
        this.parPatient = presences.stream().collect(Collectors.groupingBy(Presence::patient));
    }

    /** Lieu de l'administration ; vide si aucun mouvement connu ne couvre son instant (séjour inconnu). */
    public Optional<Lieu> lieuDe(Dose dose) {
        return parPatient.getOrDefault(dose.patient(), List.of()).stream()
                .filter(presence -> dose.sejour().map(presence.sejour()::equals).orElse(true))
                .filter(presence -> presence.couvre(dose.instant()))
                .findFirst().map(Presence::lieu);
    }
}
