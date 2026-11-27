package ca.vinaitsolution.vinamedic.patient.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Tri;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.patient.api.dto.RecherchePatientsDemande;
import ca.vinaitsolution.vinamedic.patient.application.critere.ChampTriPatient;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresRecherchePatients;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class RecherchePatientsMappeurTest {

    @Test
    void doitAppliquerLesValeursParDefaut() {
        // Act
        CriteresRecherchePatients criteres = RecherchePatientsMappeur.criteres(new RecherchePatientsDemande(" ", null,
                null, null, null, null));

        // Assert
        assertThat(criteres.prefixeNom()).isEmpty();
        assertThat(criteres.page().pagination().page()).isEqualTo(1);
        assertThat(criteres.page().pagination().taille()).isEqualTo(20);
        assertThat(criteres.page().tri()).isEqualTo(new Tri<>(ChampTriPatient.NOM, false));
    }

    @Test
    void doitConvertirUnIdentifiantRecherche() {
        // Act
        CriteresRecherchePatients criteres = RecherchePatientsMappeur.criteres(new RecherchePatientsDemande(null, null,
                new RecherchePatientsDemande.IdentifiantRecherche("NAS", "046454286"), 2, 50, "-dateNaissance"));

        // Assert
        assertThat(criteres.identifiant()).isEqualTo(Optional.of(new CriteresRecherchePatients.Identifiant("NAS",
                "046454286")));
        assertThat(criteres.page().tri()).isEqualTo(new Tri<>(ChampTriPatient.DATE_NAISSANCE, true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"prenom", "-", "nom;DROP TABLE"})
    void doitRefuserUnTriHorsListeBlanche(String tri) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> RecherchePatientsMappeur.tri(tri));
    }

    @Test
    void doitMasquerLaValeurRechercheeDansLesTraces() {
        // Act
        String trace = new RecherchePatientsDemande.IdentifiantRecherche("NAS", "046454286").toString();

        // Assert
        assertThat(trace).doesNotContain("046454286");
    }
}
