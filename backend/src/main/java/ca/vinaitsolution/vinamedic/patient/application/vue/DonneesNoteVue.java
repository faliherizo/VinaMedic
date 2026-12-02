package ca.vinaitsolution.vinamedic.patient.application.vue;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Données d'un usager imprimées sur une note (EF-16) : nom, prénom, naissance, libellés du sexe par langue, dossier et NAM en clair.
 * Remises au rendu, jamais conservées ni journalisées ; aucune n'apparaît dans {@code toString}.
 */
public record DonneesNoteVue(String nom, String prenom, LocalDate dateNaissance, Map<String, String> sexe, Optional<String> dossier,
                             Optional<String> assuranceMaladie) {

    public DonneesNoteVue {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(prenom, "prenom");
        Objects.requireNonNull(dateNaissance, "dateNaissance");
        sexe = Map.copyOf(sexe);
        Objects.requireNonNull(dossier, "dossier");
        Objects.requireNonNull(assuranceMaladie, "assuranceMaladie");
    }

    @Override
    public String toString() {
        return "DonneesNoteVue[***]";
    }
}
