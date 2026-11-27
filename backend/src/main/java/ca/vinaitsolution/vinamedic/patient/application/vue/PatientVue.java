package ca.vinaitsolution.vinamedic.patient.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Fiche patient (UI-32) : état civil, identifiants masqués et sexe (valeur du catalogue désigné, ST-13 bis). */
public record PatientVue(UUID id, String nom, String prenom, LocalDate dateNaissance, String etatIdentite,
                         List<IdentifiantMasqueVue> identifiants, Optional<UUID> sexeId) {

    public PatientVue {
        identifiants = List.copyOf(identifiants);
    }
}
