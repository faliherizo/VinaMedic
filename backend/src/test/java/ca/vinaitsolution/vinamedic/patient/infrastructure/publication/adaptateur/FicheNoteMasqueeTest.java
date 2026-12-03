package ca.vinaitsolution.vinamedic.patient.infrastructure.publication.adaptateur;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Règle 11 : l'identité de l'usager remise au PDF d'une note (VM-13) ne paraît dans aucun {@code toString()}. */
class FicheNoteMasqueeTest {

    @Test
    void doitTaireLIdentiteDeLUsager() {
        // Arrange
        DonneesNotePatientAdaptateur.Fiche fiche = new DonneesNotePatientAdaptateur.Fiche("Tremblay", "Gisèle", LocalDate.parse("1948-03-02"),
                Optional.empty());

        // Act
        String texte = fiche.toString();

        // Assert
        assertThat(texte).isEqualTo("Fiche[***]").doesNotContain("Tremblay", "Gisèle", "1948");
    }
}
