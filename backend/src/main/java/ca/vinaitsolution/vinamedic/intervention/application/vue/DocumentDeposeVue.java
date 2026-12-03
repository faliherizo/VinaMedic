package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Ce qu'un dépôt remet au dossier de l'usager (VM-13c) : identifiants du dépôt et de la note, version déposée et version remplacée
 * (MDM^T10), contenu minimal et signature (DV-2.15), PDF/A. Renseignements de santé : aucun dans {@code toString()}.
 */
public record DocumentDeposeVue(UUID depot, UUID note, Versions versions, DocumentNoteVue document, byte[] pdf) {

    /** Version déposée et, pour un remplacement, la version déposée qu'elle remplace. */
    public record Versions(int deposee, Optional<Integer> remplacee) {

        public Versions {
            Objects.requireNonNull(remplacee, "remplacee");
        }
    }

    public DocumentDeposeVue {
        Objects.requireNonNull(depot, "depot");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(versions, "versions");
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(pdf, "pdf");
    }

    @Override
    public String toString() {
        return "DocumentDeposeVue[depot=" + depot + "]";
    }
}
