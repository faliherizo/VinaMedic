package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Administration d'un usager telle que listée à l'écran, avec son état : {@code EN_VIGUEUR}, {@code REMPLACEE} (close par un
 * remplacement) ou {@code ANNULEE} (close par une annulation).
 */
public record AdministrationVue(UUID id, Molecule molecule, BigDecimal quantite, String unite, String voie,
                                LocalDateTime administreeLe, LocalDate jour, Optional<String> frequence,
                                Optional<String> ordonnanceSource, String identifiantSource, Optional<UUID> sejourId,
                                String etat, Instant recueLe) {

    /** Antimicrobien administré, tel que nommé par le référentiel du tenant. */
    public record Molecule(UUID id, String code, String abreviation, Map<String, String> libelles) {

        public Molecule {
            libelles = Map.copyOf(libelles);
        }
    }
}
