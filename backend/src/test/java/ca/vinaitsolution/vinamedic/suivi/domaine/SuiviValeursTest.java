package ca.vinaitsolution.vinamedic.suivi.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.LigneTempsConsultee;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.LigneTempsTropVolumineuse;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.EcartTolere;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FenetreJours;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FuseauPlateforme;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.JourAdministre;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PeriodeAntibiotique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Objets valeur, événement et exceptions du module suivi (VM-08) : fenêtre, écart toléré, jour civil, codes stables. */
class SuiviValeursTest {

    private static final LocalDate DU = LocalDate.parse("2026-11-01");
    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-28");
    private static final JourAdministre.Traitement PTZ_IV = new JourAdministre.Traitement("PIP-TAZO", "IV");

    @Test
    void doitAdmettreUneFenetreDeQuatreVingtDouzeJours() {
        // Act
        FenetreJours fenetre = new FenetreJours(DU, DU.plusDays(91));

        // Assert
        assertThat(fenetre.jours()).hasSize(92).startsWith(DU).endsWith(DU.plusDays(91));
    }

    @Test
    void doitAdmettreUneFenetreDUnJour() {
        // Act
        FenetreJours fenetre = new FenetreJours(DU, DU);

        // Assert
        assertThat(fenetre.jours()).containsExactly(DU);
        assertThat(fenetre.debut()).isEqualTo(LocalDateTime.parse("2026-11-01T00:00"));
        assertThat(fenetre.finExclue()).isEqualTo(LocalDateTime.parse("2026-11-02T00:00"));
    }

    @ParameterizedTest(name = "{0} jours après le début")
    @ValueSource(ints = {-1, 92, 400})
    void doitRefuserUneFenetreInverseeOuTropLongueEnNommantLaFin(int ecart) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FenetreJours(DU, DU.plusDays(ecart)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("au", "suivi.ligne-temps.periode-invalide"));
    }

    @Test
    void doitDeduireLesQuatorzeJoursFinissantAujourdhuiSansBorne() {
        // Act
        FenetreJours fenetre = FenetreJours.demandee(Optional.empty(), Optional.empty(), AUJOURDHUI);

        // Assert
        assertThat(fenetre).isEqualTo(new FenetreJours(LocalDate.parse("2026-11-15"), AUJOURDHUI));
    }

    @Test
    void doitDeduireLaFinDeQuatorzeJoursDepuisLeDebut() {
        // Act
        FenetreJours fenetre = FenetreJours.demandee(Optional.of(DU), Optional.empty(), AUJOURDHUI);

        // Assert
        assertThat(fenetre).isEqualTo(new FenetreJours(DU, LocalDate.parse("2026-11-14")));
    }

    @Test
    void doitDeduireLeDebutDeQuatorzeJoursAvantLaFin() {
        // Act
        FenetreJours fenetre = FenetreJours.demandee(Optional.empty(), Optional.of(LocalDate.parse("2026-11-14")), AUJOURDHUI);

        // Assert
        assertThat(fenetre).isEqualTo(new FenetreJours(DU, LocalDate.parse("2026-11-14")));
    }

    @Test
    void doitGarderLesDeuxBornesFournies() {
        // Act
        FenetreJours fenetre = FenetreJours.demandee(Optional.of(DU), Optional.of(DU.plusDays(2)), AUJOURDHUI);

        // Assert
        assertThat(fenetre).isEqualTo(new FenetreJours(DU, DU.plusDays(2)));
    }

    @Test
    void doitDireSiUnJourEstDansLaFenetre() {
        // Arrange
        FenetreJours fenetre = new FenetreJours(DU, DU.plusDays(2));

        // Act
        List<Boolean> contenus = Stream.of(DU.minusDays(1), DU, DU.plusDays(2), DU.plusDays(3)).map(fenetre::contient).toList();

        // Assert
        assertThat(contenus).containsExactly(false, true, true, false);
    }

    @ParameterizedTest(name = "{0} jours")
    @ValueSource(ints = {-1, 4})
    void doitRefuserUnEcartTolereHorsBornes(int jours) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new EcartTolere(jours));
    }

    @ParameterizedTest(name = "{0} jours")
    @ValueSource(ints = {0, 3})
    void doitLireUneMargeDUnJourDePlusQueLEcart(int jours) {
        // Act
        int marge = new EcartTolere(jours).marge();

        // Assert
        assertThat(marge).isEqualTo(jours + 1);
    }

    @Test
    void doitDaterUnInstantAuJourCivilDuFuseau() {
        // Arrange
        FuseauPlateforme fuseau = new FuseauPlateforme(ZoneId.of("America/Toronto"));

        // Act
        LocalDate jour = fuseau.jourDe(Instant.parse("2026-11-04T03:30:00Z"));

        // Assert
        assertThat(jour).isEqualTo(LocalDate.parse("2026-11-03"));
    }

    @Test
    void doitRefuserUnePeriodeInversee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PeriodeAntibiotique(PTZ_IV, DU.plusDays(1), DU,
                new PeriodeAntibiotique.Debordement(false, false), List.of()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullites")
    void doitRefuserUneValeurObligatoireAbsente(String cas, ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<Arguments> nullites() {
        BigDecimal quantite = BigDecimal.ONE;
        PeriodeAntibiotique.Debordement aucun = new PeriodeAntibiotique.Debordement(false, false);
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Acteur acteur = new Acteur("pharmacienne");
        UUID patient = UUID.randomUUID();
        return Stream.of(
                Arguments.of("fenêtre sans début", (ThrowingCallable) () -> new FenetreJours(null, DU)),
                Arguments.of("fenêtre sans fin", (ThrowingCallable) () -> new FenetreJours(DU, null)),
                Arguments.of("fuseau", (ThrowingCallable) () -> new FuseauPlateforme(null)),
                Arguments.of("traitement sans molécule", (ThrowingCallable) () -> new JourAdministre.Traitement(null, "IV")),
                Arguments.of("traitement sans voie", (ThrowingCallable) () -> new JourAdministre.Traitement("VANCO", null)),
                Arguments.of("jour sans traitement", (ThrowingCallable) () -> new JourAdministre(null, DU, 1, quantite, "G")),
                Arguments.of("jour sans date", (ThrowingCallable) () -> new JourAdministre(PTZ_IV, null, 1, quantite, "G")),
                Arguments.of("jour sans quantité", (ThrowingCallable) () -> new JourAdministre(PTZ_IV, DU, 1, null, "G")),
                Arguments.of("jour sans unité", (ThrowingCallable) () -> new JourAdministre(PTZ_IV, DU, 1, quantite, null)),
                Arguments.of("période sans traitement", (ThrowingCallable) () -> new PeriodeAntibiotique(null, DU, DU, aucun,
                        List.of())),
                Arguments.of("période sans début", (ThrowingCallable) () -> new PeriodeAntibiotique(PTZ_IV, null, DU, aucun,
                        List.of())),
                Arguments.of("période sans fin", (ThrowingCallable) () -> new PeriodeAntibiotique(PTZ_IV, DU, null, aucun,
                        List.of())),
                Arguments.of("période sans débordement", (ThrowingCallable) () -> new PeriodeAntibiotique(PTZ_IV, DU, DU, null,
                        List.of())),
                Arguments.of("consultation sans tenant", (ThrowingCallable) () -> new LigneTempsConsultee(null, acteur, patient,
                        DU, DU)),
                Arguments.of("consultation sans acteur", (ThrowingCallable) () -> new LigneTempsConsultee(locataire, null, patient,
                        DU, DU)),
                Arguments.of("consultation sans usager", (ThrowingCallable) () -> new LigneTempsConsultee(locataire, acteur, null,
                        DU, DU)),
                Arguments.of("consultation sans début", (ThrowingCallable) () -> new LigneTempsConsultee(locataire, acteur, patient,
                        null, DU)),
                Arguments.of("consultation sans fin", (ThrowingCallable) () -> new LigneTempsConsultee(locataire, acteur, patient,
                        DU, null)));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("exceptions")
    void doitPorterUnCodeStable(ExceptionMetier exception, String code) {
        // Act
        String porte = exception.code();

        // Assert
        assertThat(porte).isEqualTo(code);
    }

    static Stream<Arguments> exceptions() {
        return Stream.of(
                Arguments.of(new PatientInconnu(), "suivi.patient-introuvable"),
                Arguments.of(new LigneTempsTropVolumineuse(), "suivi.ligne-temps.trop-volumineuse"));
    }
}
