package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Version courante d'un résultat, en types neutres (mêmes faits que l'événement ResultatRecu). */
public record ResultatHistoriqueVue(UUID resultat, UUID patient, Optional<UUID> sejour, UUID typeSpecimen, List<UUID> organismes,
                                    LocalDateTime preleveLe) {

    public ResultatHistoriqueVue {
        organismes = List.copyOf(organismes);
    }
}
