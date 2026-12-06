package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.UnitesTropPeuplees;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Filtre par unité d'une liste d'interventions (VM-26, ADR 0065) : l'unité d'une intervention est celle où son usager séjourne
 * aujourd'hui, lue par le port publié des séjours en cours. Sans filtre d'unité, aucune restriction ; module {@code parcours}
 * désactivé pour le tenant : aucun usager ne répond ; au-delà de {@value #BORNE} usagers, refus explicite.
 */
public class UsagersDesUnites {

    /** Usagers en séjour lus pour un filtre d'unité ; au-delà, la lecture est refusée (jamais tronquée). */
    public static final int BORNE = SejoursEnCours.LIMITE_MAXIMALE;
    static final String PARCOURS = "parcours";

    private final SejoursEnCours sejours;
    private final ModulesInactifs modules;

    public UsagersDesUnites(SejoursEnCours sejours, ModulesInactifs modules) {
        this.sejours = sejours;
        this.modules = modules;
    }

    /** @throws UnitesTropPeuplees si les unités comptent plus de {@value #BORNE} usagers en séjour */
    public Optional<Set<UUID>> resoudre(LocataireId locataire, Set<UUID> unites) {
        if (unites.isEmpty()) {
            return Optional.empty();
        }
        if (modules.modulesInactifs(locataire).contains(PARCOURS)) {
            return Optional.of(Set.of());
        }
        LotSejoursEnCoursVue lot = sejours.dansLesUnites(locataire, unites.stream().map(UUID::toString).collect(Collectors.toSet()),
                BORNE);
        if (lot.depasse()) {
            throw new UnitesTropPeuplees();
        }
        return Optional.of(lot.sejours().stream().map(SejourEnCoursVue::patientId).collect(Collectors.toSet()));
    }
}
