package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Une réadmission (ST-18, règle 3) : séjour index (visite, sortie), séjour de réadmission (installation, admission), écart en jours.
 * Aucun nom ni identifiant de patient au sens de l'ADR 0006 : seuls l'identifiant technique du patient (fiche ouverte selon les droits) et
 * le numéro de visite figurent. Le séjour et l'installation de réadmission sont absents quand cette installation est hors de la portée de
 * l'utilisateur (MT-07) : la réadmission reste comptée, le taux étant régional, mais son lieu n'est pas révélé.
 */
public record ReadmissionVue(UUID sejourIndex, String visiteIndex, LocalDateTime sortiLe, UUID patientId, Optional<UUID> sejourReadmission,
                             Optional<UUID> installationReadmission, LocalDateTime readmisLe, long joursEcart) {

    /** Même réadmission sans son séjour ni son installation (installation hors portée). */
    public ReadmissionVue masquee() {
        return new ReadmissionVue(sejourIndex, visiteIndex, sortiLe, patientId, Optional.empty(), Optional.empty(), readmisLe, joursEcart);
    }
}
