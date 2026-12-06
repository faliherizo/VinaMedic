package ca.vinaitsolution.vinamedic.parcours.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.critere.ChampTriSejour;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresSejours;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejourLecture;
import ca.vinaitsolution.vinamedic.parcours.application.requete.ListerSejoursInstallationRequete;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.ListerSejoursInstallationGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.TraductionCliniqueGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.patient.doublure.CataloguesPatientFixes;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Liste des séjours d'une installation (ST-16 a, règle 6) : validation, portée, horloge, traduction. */
class ListerSejoursInstallationTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-19");
    private static final Pagination PAGE = new Pagination(1, 20);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID hull = UUID.randomUUID();
    private final AtomicReference<CriteresSejours> transmis = new AtomicReference<>();
    private final SejourLecture lecture = new SejourLecture() {
        @Override
        public List<SejourVue> sejoursDe(LocataireId tenant, PatientRef patient) {
            return List.of();
        }

        @Override
        public Page<SejourListeVue> sejours(LocataireId tenant, CriteresSejours criteres) {
            transmis.set(criteres);
            return new Page<>(List.of(new SejourListeVue(UUID.randomUUID(), UUID.randomUUID(), "V-1", AUJOURDHUI.atStartOfDay(),
                    Optional.empty(), 0, CliniqueVue.VIDE, new SejourListeVue.ProfilVue(Optional.of("F"), Optional.of(86)))), 1, 20, 1);
        }
    };

    @Test
    void doitTransmettreLesCriteresEtLaFinDuJourCommeMaintenant() {
        // Act
        Page<SejourListeVue> page = gestionnaire(Optional.empty()).traiter(requete(LocalDate.parse("2026-10-01"), Optional.of(2), Optional.of(9)));

        // Assert
        assertThat(page.total()).isEqualTo(1);
        assertThat(transmis.get().maintenant()).isEqualTo(LocalDateTime.parse("2026-11-20T00:00"));
        assertThat(transmis.get().tri()).isEqualTo(new CriteresSejours.Tri(ChampTriSejour.DUREE, true));
    }

    @Test
    void doitRendreUnePageVidePourUneInstallationHorsPortee() {
        // Act
        Page<SejourListeVue> page = gestionnaire(Optional.of(Set.of(UUID.randomUUID()))).traiter(requete(LocalDate.parse("2026-10-01"),
                Optional.empty(), Optional.empty()));

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(transmis.get()).isNull();
    }

    @ParameterizedTest
    @CsvSource(value = {"2026-10-01, -1, 5, duree", "2026-10-01, 9, 2, duree", "2026-10-01, 0, -3, duree", "2025-11-18, 0, 5, periode",
            "2026-12-01, 0, 5, periode", "AUCUN, 0, 5, periode"}, nullValues = "AUCUN")
    void doitRefuserUnePeriodeOuDesDureesInvalides(LocalDate debut, int minimum, int maximum, String champ) {
        // Act
        List<ErreurChamp> erreurs = catchThrowableOfType(ValidationEchouee.class, () -> gestionnaire(Optional.empty())
                .traiter(requete(debut, Optional.of(minimum), Optional.of(maximum)))).erreurs();

        // Assert
        assertThat(erreurs).extracting(ErreurChamp::champ).containsExactly(champ);
    }

    @ParameterizedTest
    @CsvSource(value = {"-1, AUCUN", "AUCUN, 151", "70, 60"}, nullValues = "AUCUN")
    void doitRefuserDesAgesHorsBornesOuInverses(Integer minimum, Integer maximum) {
        // Arrange
        ListerSejoursInstallationRequete demande = new ListerSejoursInstallationRequete(locataire, hull, new CriteresSejours.Periode(
                LocalDate.parse("2026-10-01"), LocalDate.parse("2026-11-19")), new CriteresSejours.Filtres(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), new CriteresSejours.Profil(Optional.empty(), Optional.ofNullable(minimum), Optional.ofNullable(maximum)), Optional.empty()),
                new ListerSejoursInstallationRequete.Affichage(new CriteresSejours.Tri(ChampTriSejour.AGE, true), PAGE));

        // Act
        List<ErreurChamp> erreurs = catchThrowableOfType(ValidationEchouee.class, () -> gestionnaire(Optional.empty()).traiter(demande)).erreurs();

        // Assert
        assertThat(erreurs).extracting(ErreurChamp::champ, ErreurChamp::code).containsExactly(tuple("age", "parcours.sejours.age-invalide"));
    }

    @Test
    void doitAccepterDesAgesDansLesBornes() {
        // Arrange
        ListerSejoursInstallationRequete demande = new ListerSejoursInstallationRequete(locataire, hull, new CriteresSejours.Periode(
                LocalDate.parse("2026-10-01"), LocalDate.parse("2026-11-19")), new CriteresSejours.Filtres(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), new CriteresSejours.Profil(Optional.of("F"), Optional.of(0), Optional.of(150)), Optional.empty()),
                new ListerSejoursInstallationRequete.Affichage(new CriteresSejours.Tri(ChampTriSejour.AGE, false), PAGE));

        // Act
        Page<SejourListeVue> page = gestionnaire(Optional.empty()).traiter(demande);

        // Assert
        assertThat(page.elements()).singleElement().extracting(SejourListeVue::profil)
                .isEqualTo(new SejourListeVue.ProfilVue(Optional.of("F"), Optional.of(86)));
        assertThat(transmis.get().filtres().profil().sexe()).contains("F");
    }

    private ListerSejoursInstallationGestionnaire gestionnaire(Optional<Set<UUID>> portee) {
        return new ListerSejoursInstallationGestionnaire(lecture, permission -> portee, new TraductionCliniqueGestionnaire(new CataloguesPatientFixes(), new CataloguesPatientFixes()),
                horloge());
    }

    private ListerSejoursInstallationRequete requete(LocalDate debut, Optional<Integer> minimum, Optional<Integer> maximum) {
        return new ListerSejoursInstallationRequete(locataire, hull, new CriteresSejours.Periode(debut, LocalDate.parse("2026-11-19")),
                new CriteresSejours.Filtres(Optional.empty(), Optional.empty(), minimum, maximum),
                new ListerSejoursInstallationRequete.Affichage(new CriteresSejours.Tri(ChampTriSejour.DUREE, true), PAGE));
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.parse("2026-11-19T15:00:00Z");
            }

            @Override
            public LocalDate aujourdhui() {
                return AUJOURDHUI;
            }
        };
    }
}
