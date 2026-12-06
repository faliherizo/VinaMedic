package ca.vinaitsolution.vinamedic.identite.api;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.identite.api.dto.JournalAccesDemande;
import ca.vinaitsolution.vinamedic.identite.api.traducteur.JournalAccesTraducteur;
import ca.vinaitsolution.vinamedic.identite.application.critere.CriteresJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Filtres du journal des accès (EF-34, VM-21) : jours inclusifs lus dans le fuseau du service en période semi-ouverte, côté absent
 * ouvert, sujet nettoyé et borné, nature de la liste fermée.
 */
class JournalAccesTraducteurTest {

    private static final ZoneId MONTREAL = ZoneId.of("America/Toronto");
    private static final LocalDate LE_1ER = LocalDate.parse("2026-12-01");
    private static final LocalDate LE_5 = LocalDate.parse("2026-12-05");
    private static final Instant MINUIT_1ER = Instant.parse("2026-12-01T05:00:00Z");
    private static final Instant MINUIT_6 = Instant.parse("2026-12-06T05:00:00Z");

    private static JournalAccesDemande demande(List<String> natures, String sujet, LocalDate debut, LocalDate fin) {
        return new JournalAccesDemande(natures, sujet, debut, fin, null, null);
    }

    static Stream<Arguments> periodes() {
        return Stream.of(
                Arguments.of(LE_1ER, LE_5, Optional.of(new CriteresJournalAcces.Periode(MINUIT_1ER, MINUIT_6))),
                Arguments.of(LE_1ER, null, Optional.of(new CriteresJournalAcces.Periode(MINUIT_1ER, Instant.parse("9999-12-31T00:00:00Z")))),
                Arguments.of(null, LE_5, Optional.of(new CriteresJournalAcces.Periode(Instant.EPOCH, MINUIT_6))),
                Arguments.of(null, null, Optional.empty()));
    }

    @ParameterizedTest(name = "du {0} au {1}")
    @MethodSource("periodes")
    void doitLireLesJoursInclusEnPeriodeSemiOuverte(LocalDate debut, LocalDate fin, Optional<CriteresJournalAcces.Periode> attendue) {
        // Act
        CriteresJournalAcces criteres = JournalAccesTraducteur.criteres(demande(null, null, debut, fin), MONTREAL);

        // Assert
        assertThat(criteres).isEqualTo(new CriteresJournalAcces(Set.of(), Optional.empty(), attendue));
    }

    static Stream<Arguments> sujets() {
        return Stream.of(Arguments.of("  jtremblay  ", Optional.of("jtremblay")), Arguments.of("   ", Optional.empty()),
                Arguments.of("x".repeat(200), Optional.of("x".repeat(200))));
    }

    @ParameterizedTest(name = "sujet « {0} »")
    @MethodSource("sujets")
    void doitNettoyerLeSujet(String sujet, Optional<String> attendu) {
        // Act
        CriteresJournalAcces criteres = JournalAccesTraducteur.criteres(demande(List.of("DECONNEXION"), sujet, null, null), MONTREAL);

        // Assert
        assertThat(criteres).isEqualTo(new CriteresJournalAcces(Set.of(EvenementAcces.Nature.DECONNEXION), attendu, Optional.empty()));
    }

    static Stream<Arguments> refus() {
        return Stream.of(
                Arguments.of((ThrowingCallable) () -> JournalAccesTraducteur.criteres(demande(null, null, LE_5, LE_1ER), MONTREAL),
                        new ErreurChamp("fin", JournalAccesTraducteur.PERIODE_INVALIDE)),
                Arguments.of((ThrowingCallable) () -> JournalAccesTraducteur.criteres(demande(null, "x".repeat(201), null, null), MONTREAL),
                        new ErreurChamp("sujet", JournalAccesTraducteur.SUJET_INVALIDE)),
                Arguments.of((ThrowingCallable) () -> JournalAccesTraducteur.criteres(demande(List.of("INCONNUE"), null, null, null), MONTREAL),
                        new ErreurChamp("nature", JournalAccesTraducteur.NATURE_INCONNUE)));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("refus")
    void doitRefuserUnFiltreInvalideSurSonChamp(ThrowingCallable traduction, ErreurChamp attendue) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(traduction).extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(attendue);
    }
}
