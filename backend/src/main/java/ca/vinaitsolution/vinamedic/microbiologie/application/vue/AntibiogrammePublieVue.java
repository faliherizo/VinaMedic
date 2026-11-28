package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Version courante d'un antibiogramme telle que la publie {@code HistoriqueAntibiogrammes} (VM-08, VM-14), en types neutres :
 * usager, résultat, installation du connecteur, organisme et spécimen (valeurs de catalogue), statut, numéro, prélèvement, lignes.
 */
public record AntibiogrammePublieVue(UUID antibiogramme, UUID resultat, UUID patient, Optional<UUID> sejour, UUID installation,
                                     UUID organisme, UUID typeSpecimen, String statut, int version, LocalDateTime preleveLe,
                                     List<AntibiogrammeVue.SensibiliteVue> sensibilites) {

    public AntibiogrammePublieVue {
        sensibilites = List.copyOf(sensibilites);
    }
}
