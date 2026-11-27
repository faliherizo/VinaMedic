package ca.vinaitsolution.vinamedic.patient.application.vue;

import java.time.LocalDate;
import java.util.UUID;

/** Identité d'un patient remise à un export nominatif (ST-08) ; jamais d'identifiant (NAM, dossier) ni de journalisation du contenu. */
public record IdentiteVue(UUID id, String nom, String prenom, LocalDate dateNaissance) {
}
