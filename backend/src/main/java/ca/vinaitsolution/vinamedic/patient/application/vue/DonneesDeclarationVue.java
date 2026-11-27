package ca.vinaitsolution.vinamedic.patient.application.vue;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Données d'un patient exigées par une déclaration externe (ST-07 c, addenda 01 A-15) : numéro de dossier en clair, date de naissance,
 * code du sexe. Remises au moment de l'envoi, jamais conservées ni journalisées par l'appelant ; aucune n'apparaît dans {@code toString}.
 */
public record DonneesDeclarationVue(Optional<String> dossier, LocalDate dateNaissance, Optional<String> sexe) {

    public DonneesDeclarationVue {
        Objects.requireNonNull(dossier, "dossier");
        Objects.requireNonNull(dateNaissance, "dateNaissance");
        Objects.requireNonNull(sexe, "sexe");
    }

    @Override
    public String toString() {
        return "DonneesDeclarationVue[***]";
    }
}
