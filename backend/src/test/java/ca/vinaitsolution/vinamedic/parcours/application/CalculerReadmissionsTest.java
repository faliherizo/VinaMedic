package ca.vinaitsolution.vinamedic.parcours.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresReadmission;
import ca.vinaitsolution.vinamedic.parcours.application.port.MesureReadmissions;
import ca.vinaitsolution.vinamedic.parcours.application.requete.CalculerReadmissionsRequete;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.CalculerReadmissionsGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionsVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Taux de réadmission (ST-18, règles 1 et 2) sur une lecture fixe : validation, portée, comptes et détail. */
class CalculerReadmissionsTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID INSTALLATION = UUID.randomUUID();
    private static final UUID AILLEURS = UUID.randomUUID();
    private static final LocalDate DEBUT = LocalDate.parse("2026-11-01");
    private final List<CriteresReadmission> demandes = new ArrayList<>();
    private final List<String> lectures = new ArrayList<>();
    private long index = 2;
    private long readmissions = 1;
    private boolean estDansLaPortee = true;

    private final MesureReadmissions lecture = new MesureReadmissions() {
        @Override
        public long sejoursIndex(LocataireId locataire, CriteresReadmission criteres) {
            demandes.add(criteres);
            return index;
        }

        @Override
        public long readmissions(LocataireId locataire, CriteresReadmission criteres) {
            return readmissions;
        }

        @Override
        public Page<ReadmissionVue> detail(LocataireId locataire, CriteresReadmission criteres) {
            lectures.add("detail");
            return new Page<>(List.of(new ReadmissionVue(UUID.randomUUID(), "V-1", LocalDateTime.parse("2026-11-05T10:00"), UUID.randomUUID(),
                    Optional.of(UUID.randomUUID()), Optional.of(AILLEURS), LocalDateTime.parse("2026-11-17T08:00"), 12)), 1, 20, 1);
        }
    };

    private final PorteeUtilisateur portee = permission -> estDansLaPortee ? Optional.empty() : Optional.of(Set.of(UUID.randomUUID()));

    private Optional<ReadmissionsVue> calculer(LocalDate debut, LocalDate fin, Integer delai) {
        return calculer(portee, debut, fin, delai);
    }

    private Optional<ReadmissionsVue> calculer(PorteeUtilisateur porteeUtilisee, LocalDate debut, LocalDate fin, Integer delai) {
        return new CalculerReadmissionsGestionnaire(lecture, porteeUtilisee).traiter(new CalculerReadmissionsRequete(LOCATAIRE, INSTALLATION, debut, fin, delai,
                new Pagination(1, 20)));
    }

    @Test
    void doitMasquerLeLieuDUneReadmissionHorsDeLaPorteeSansCesserDeLaCompter() {
        // Arrange
        PorteeUtilisateur seulementLInstallation = permission -> Optional.of(Set.of(INSTALLATION));

        // Act
        Optional<ReadmissionsVue> vue = calculer(seulementLInstallation, DEBUT, DEBUT.plusDays(29), null);

        // Assert
        assertThat(vue).get().satisfies(resultat -> {
            assertThat(resultat.readmissions()).isEqualTo(1);
            assertThat(resultat.detail().elements()).singleElement().satisfies(ligne -> {
                assertThat(ligne.installationReadmission()).isEmpty();
                assertThat(ligne.sejourReadmission()).isEmpty();
                assertThat(ligne.joursEcart()).isEqualTo(12);
            });
        });
    }

    @Test
    void doitMontrerLeLieuDUneReadmissionDansLaPortee() {
        // Act
        Optional<ReadmissionsVue> vue = calculer(DEBUT, DEBUT.plusDays(29), null);

        // Assert
        assertThat(vue).get().satisfies(resultat -> assertThat(resultat.detail().elements()).singleElement()
                .satisfies(ligne -> assertThat(ligne.installationReadmission()).contains(AILLEURS)));
    }

    @Test
    void doitCompterLesSejoursIndexEtLesReadmissionsAvecLeurTaux() {
        // Act
        Optional<ReadmissionsVue> vue = calculer(DEBUT, DEBUT.plusDays(29), null);

        // Assert
        assertThat(vue).get().satisfies(resultat -> {
            assertThat(resultat.sejoursIndex()).isEqualTo(2);
            assertThat(resultat.readmissions()).isEqualTo(1);
            assertThat(resultat.taux()).contains(new BigDecimal("50.00"));
            assertThat(resultat.delaiJours()).isEqualTo(30);
            assertThat(resultat.detail().elements()).hasSize(1);
        });
        assertThat(demandes).singleElement().satisfies(criteres -> assertThat(criteres.delaiJours()).isEqualTo(30));
    }

    @Test
    void doitTransmettreLeDelaiDemande() {
        // Act
        calculer(DEBUT, DEBUT.plusDays(29), 60);

        // Assert
        assertThat(demandes).singleElement().satisfies(criteres -> assertThat(criteres.delaiJours()).isEqualTo(60));
    }

    @Test
    void doitNeLireAucunDetailSansReadmission() {
        // Arrange
        readmissions = 0;

        // Act
        Optional<ReadmissionsVue> vue = calculer(DEBUT, DEBUT.plusDays(29), null);

        // Assert
        assertThat(vue).get().satisfies(resultat -> assertThat(resultat.detail().elements()).isEmpty());
        assertThat(lectures).isEmpty();
    }

    @Test
    void doitNeRienRendreHorsDeLaPortee() {
        // Arrange
        estDansLaPortee = false;

        // Act
        Optional<ReadmissionsVue> vue = calculer(DEBUT, DEBUT.plusDays(29), null);

        // Assert
        assertThat(vue).isEmpty();
        assertThat(demandes).isEmpty();
    }

    @Test
    void doitRefuserUnePeriodeDePlusDe366Jours() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calculer(DEBUT, DEBUT.plusDays(400), null))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(erreur -> erreur.champ()).containsExactly("periode"));
    }

    @Test
    void doitRefuserUnePeriodeInversee() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calculer(DEBUT, DEBUT.minusDays(1), null));
    }

    @Test
    void doitRefuserUnePeriodeIncomplete() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calculer(null, DEBUT, null));
    }

    @Test
    void doitRefuserUneFinAbsente() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calculer(DEBUT, null, null));
    }

    @Test
    void doitRefuserUnDelaiHorsBornes() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> calculer(DEBUT, DEBUT.plusDays(29), 0))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(erreur -> erreur.champ()).containsExactly("delaiJours"));
    }
}
