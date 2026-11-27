package ca.vinaitsolution.vinamedic.parcours.application;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.TraductionCliniqueGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourVue;
import ca.vinaitsolution.vinamedic.patient.doublure.CataloguesPatientFixes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Traduction à la lecture de la spécialité et de la raison d'admission (ST-16 a, règle 3, ADR 0027). */
class TraductionCliniqueTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final CataloguesPatientFixes catalogues = new CataloguesPatientFixes();
    private final TraductionCliniqueGestionnaire traduction = new TraductionCliniqueGestionnaire(catalogues, catalogues);
    private UUID specialites;

    @BeforeEach
    void configurer() {
        specialites = catalogues.catalogue("specialite");
        UUID medecine = catalogues.valeur(specialites, "MEDECINE", true);
        catalogues.correspondance(specialites, "CLINIBASE", "MED", medecine);
        catalogues.designer(TraductionCliniqueGestionnaire.ROLE_SPECIALITE, specialites);
    }

    @Test
    void doitTraduireUnCodeAyantUneCorrespondance() {
        // Act
        List<SejourVue> traduits = traduction.traduire(locataire, List.of(sejour("MED", "ORTHO"), sejour("MED", "ORTHO")));

        // Assert
        assertThat(traduits).allSatisfy(sejour -> {
            assertThat(sejour.clinique().specialite()).get().extracting(CliniqueVue.CodeVue::libelles).isEqualTo(Map.of("fr-CA", "MEDECINE"));
            assertThat(sejour.clinique().raisonAdmission()).get().extracting(CliniqueVue.CodeVue::libelles).isEqualTo(Map.of());
        });
    }

    @Test
    void doitLaisserNonTraduitUnCodeSansCorrespondance() {
        // Act
        List<SejourVue> traduits = traduction.traduire(locataire, List.of(sejour("CHIR", "ORTHO")));

        // Assert
        assertThat(traduits.getFirst().clinique().specialite()).get().satisfies(code -> {
            assertThat(code.code()).isEqualTo("CHIR");
            assertThat(code.libelles()).isEmpty();
        });
    }

    @Test
    void doitConserverUnSejourSansContexteClinique() {
        // Arrange
        SejourVue sansContexte = sejour("MED", "ORTHO").avecClinique(CliniqueVue.VIDE);

        // Act
        List<SejourVue> traduits = traduction.traduire(locataire, List.of(sansContexte));

        // Assert
        assertThat(traduits).containsExactly(sansContexte);
    }

    private static SejourVue sejour(String specialite, String raison) {
        return new SejourVue(UUID.randomUUID(), UUID.randomUUID(), "V-1", LocalDateTime.parse("2026-11-02T08:30"),
                new SejourVue.Etat(Optional.empty(), Optional.empty()), List.of(), new CliniqueVue(
                Optional.of(new CliniqueVue.MedecinVue("M1", "Dupont")), Optional.of(new CliniqueVue.CodeVue("CLINIBASE", specialite, Map.of())),
                Optional.of(new CliniqueVue.CodeVue("CLINIBASE", raison, Map.of())), Optional.empty()));
    }
}
