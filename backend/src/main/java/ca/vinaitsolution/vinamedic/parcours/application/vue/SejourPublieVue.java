package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/** Séjour publié par {@code SejoursPatient} (VM-08) : installation, admission, sortie effective éventuelle (types neutres). */
public record SejourPublieVue(UUID id, UUID installationId, LocalDateTime admisLe, Optional<LocalDateTime> sortiLe) {

    /** Le séjour couvre-t-il au moins un jour de {@code [du, au]} ? Le jour de sortie est compté. */
    public boolean chevauche(LocalDate du, LocalDate au) {
        return !admisLe.toLocalDate().isAfter(au) && sortiLe.map(sortie -> !sortie.toLocalDate().isBefore(du)).orElse(true);
    }
}
