package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Unités de la portée de l'utilisateur pour la lecture de la liste (VM-26, MT-07, CLAUDE.md règle 8) : seules les unités des
 * installations où la permission de lecture vaut sont proposées et acceptées en filtre ; une unité hors portée est traitée comme une
 * unité inconnue (aucun usager), pour qu'un filtre ne révèle pas qui séjourne dans une installation non autorisée.
 *
 * @param permission permission de lecture de la liste, choisie par la configuration du module
 */
public record UnitesAutorisees(RepertoireInstallations structure, PorteeUtilisateur portee, String permission) {

    public UnitesAutorisees {
        Objects.requireNonNull(structure, "structure");
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(permission, "permission");
    }

    /** Unités du tenant dans la portée, par installation puis code. */
    public List<UniteVue> proposees(LocataireId locataire) {
        return structure.unites(locataire).stream()
                .filter(unite -> portee.autorise(permission, unite.installationId().toString())).toList();
    }

    /** Unités demandées retenues : toutes si la permission vaut pour tout le tenant, sinon celles de la portée seulement. */
    public Set<UUID> retenues(LocataireId locataire, Set<UUID> demandees) {
        if (demandees.isEmpty() || portee.installationsAutorisees(permission).isEmpty()) {
            return demandees;
        }
        Set<UUID> autorisees = proposees(locataire).stream().map(UniteVue::id).collect(Collectors.toSet());
        return demandees.stream().filter(autorisees::contains).collect(Collectors.toUnmodifiableSet());
    }
}
