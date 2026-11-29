package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.util.List;
import java.util.UUID;

/** Choix proposés à la création d'une liste (VM-09) : unités de la portée de l'utilisateur, spécialités des séjours en cours. */
public record OptionsListesVue(List<UniteVue> unites, List<UsagerListeVue.CodeVue> specialites) {

    public OptionsListesVue {
        unites = List.copyOf(unites);
        specialites = List.copyOf(specialites);
    }

    public record UniteVue(UUID id, String nom, UUID installationId, String installationNom) {
    }
}
