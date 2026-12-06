package ca.vinaitsolution.vinamedic.identite.domaine;

import ca.vinaitsolution.vinamedic.identite.domaine.entite.MaillonJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.service.ChaineJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Chaîne d'empreintes du journal des accès (EF-34, VM-21) : maillons, intégrité, retouches, retraits, point de départ, fin. */
class JournalAccesChaineTest {

    private static final UnaryOperator<String> EMPREINTE = texte -> Integer.toHexString(texte.hashCode());
    private static final Instant LE = Instant.parse("2026-12-05T14:00:00Z");
    private static final MaillonJournalAcces.Contenu CONNEXION = new MaillonJournalAcces.Contenu("CONNEXION_REUSSIE", "jtremblay", "locale",
            "10.0.0.8", "");
    private static final MaillonJournalAcces.Contenu REFUS = new MaillonJournalAcces.Contenu("CONNEXION_REFUSEE", "", "", "", "");

    private static MaillonJournalAcces apres(MaillonJournalAcces precedent, MaillonJournalAcces.Contenu contenu) {
        return MaillonJournalAcces.suivant(precedent.commeTete(), LE.plusSeconds(precedent.rang()), contenu, EMPREINTE);
    }

    @Test
    void doitChainerLePremierMaillonSurLaTeteInitiale() {
        // Act
        MaillonJournalAcces maillon = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, CONNEXION, EMPREINTE);

        // Assert
        assertThat(maillon.rang()).isEqualTo(1);
        assertThat(maillon.precedente()).isEqualTo("0".repeat(64));
        assertThat(maillon.estIntegre(EMPREINTE)).isTrue();
        assertThat(maillon.commeTete()).isEqualTo(new TeteJournalAcces(1, maillon.empreinte()));
    }

    @Test
    void doitRendreVidesLesChampsInconnusDuContenu() {
        // Act
        MaillonJournalAcces.Contenu contenu = new MaillonJournalAcces.Contenu("CONNEXION_REFUSEE", null, null, null, null);

        // Assert
        assertThat(contenu).isEqualTo(new MaillonJournalAcces.Contenu("CONNEXION_REFUSEE", "", "", "", ""));
    }

    @Test
    void doitResterIntegreApresRelectureALaMicroseconde() {
        // Arrange
        MaillonJournalAcces ecrit = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE.plusNanos(123_456_789), CONNEXION, EMPREINTE);

        // Act
        MaillonJournalAcces relu = new MaillonJournalAcces(1, LE.plusNanos(123_456_000), CONNEXION, ecrit.precedente(), ecrit.empreinte());

        // Assert
        assertThat(relu.estIntegre(EMPREINTE)).isTrue();
        assertThat(ecrit.horodatage()).isEqualTo(LE.plusNanos(123_456_000));
    }

    @Test
    void doitDetecterUnChampRetouche() {
        // Arrange
        MaillonJournalAcces ecrit = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, CONNEXION, EMPREINTE);
        MaillonJournalAcces retouche = new MaillonJournalAcces(1, LE, new MaillonJournalAcces.Contenu("CONNEXION_REUSSIE", "autre", "locale",
                "10.0.0.8", ""), ecrit.precedente(), ecrit.empreinte());

        // Act
        Optional<Long> altere = ChaineJournalAcces.premierRangAltere(TeteJournalAcces.INITIALE, List.of(retouche), EMPREINTE);

        // Assert
        assertThat(altere).contains(1L);
    }

    @Test
    void doitDeclarerIntegreUneChaineIntacteOuVide() {
        // Arrange
        MaillonJournalAcces premier = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, CONNEXION, EMPREINTE);
        MaillonJournalAcces second = apres(premier, REFUS);

        // Act
        Optional<Long> altere = ChaineJournalAcces.premierRangAltere(TeteJournalAcces.INITIALE, List.of(premier, second), EMPREINTE);

        // Assert
        assertThat(altere).isEmpty();
        assertThat(ChaineJournalAcces.premierRangAltere(TeteJournalAcces.INITIALE, List.of(), EMPREINTE)).isEmpty();
    }

    @Test
    void doitNommerLeRangDuMaillonRetireAuMilieu() {
        // Arrange
        MaillonJournalAcces premier = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, CONNEXION, EMPREINTE);
        MaillonJournalAcces second = apres(premier, REFUS);
        MaillonJournalAcces troisieme = apres(second, CONNEXION);

        // Act
        Optional<Long> altere = ChaineJournalAcces.premierRangAltere(TeteJournalAcces.INITIALE, List.of(premier, troisieme), EMPREINTE);

        // Assert
        assertThat(altere).contains(2L);
    }

    @Test
    void doitRefuserUnMaillonDeRangConsecutifMaisRattacheAUneAutreEmpreinte() {
        // Arrange
        MaillonJournalAcces premier = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, CONNEXION, EMPREINTE);
        MaillonJournalAcces etranger = MaillonJournalAcces.suivant(new TeteJournalAcces(1, "f".repeat(64)), LE, REFUS, EMPREINTE);

        // Act
        Optional<Long> altere = ChaineJournalAcces.premierRangAltere(TeteJournalAcces.INITIALE, List.of(premier, etranger), EMPREINTE);

        // Assert
        assertThat(altere).contains(2L);
    }

    @Test
    void doitPartirDuPlusAncienMaillonConserve() {
        // Arrange
        MaillonJournalAcces premier = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, CONNEXION, EMPREINTE);
        MaillonJournalAcces second = apres(premier, REFUS);
        MaillonJournalAcces troisieme = apres(second, CONNEXION);

        // Act
        TeteJournalAcces depart = ChaineJournalAcces.depart(second);

        // Assert
        assertThat(depart).isEqualTo(premier.commeTete());
        assertThat(ChaineJournalAcces.premierRangAltere(depart, List.of(second, troisieme), EMPREINTE)).isEmpty();
    }

    @Test
    void doitTrahirLesMaillonsRetiresEnFinParUneTeteEnAvance() {
        // Arrange
        MaillonJournalAcces premier = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, CONNEXION, EMPREINTE);
        MaillonJournalAcces second = apres(premier, REFUS);

        // Act
        Optional<Long> manquant = ChaineJournalAcces.rangManquantEnFin(premier.commeTete(), second.commeTete());

        // Assert
        assertThat(manquant).contains(2L);
        assertThat(ChaineJournalAcces.rangManquantEnFin(second.commeTete(), second.commeTete())).isEmpty();
    }

    static Stream<ThrowingCallable> constructionsHorsBornes() {
        return Stream.of(() -> new MaillonJournalAcces(0, LE, CONNEXION, "a", "b"), () -> new TeteJournalAcces(-1, "a"));
    }

    @ParameterizedTest
    @MethodSource("constructionsHorsBornes")
    void doitRefuserUnRangNulOuUneTeteNegative(ThrowingCallable construction) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> constructionsIncompletes() {
        return Stream.of(() -> new MaillonJournalAcces(1, null, CONNEXION, "a", "b"), () -> new MaillonJournalAcces(1, LE, null, "a", "b"),
                () -> new MaillonJournalAcces(1, LE, CONNEXION, null, "b"), () -> new MaillonJournalAcces(1, LE, CONNEXION, "a", null),
                () -> new MaillonJournalAcces.Contenu(null, "", "", "", ""), () -> new TeteJournalAcces(0, null));
    }

    @ParameterizedTest
    @MethodSource("constructionsIncompletes")
    void doitExigerChaqueChampDuMaillon(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    @Test
    void doitDistinguerUnSautDeLigneDansUnChampDUnChangementDeChamp() {
        // Arrange
        MaillonJournalAcces.Contenu dansLeSujet = new MaillonJournalAcces.Contenu("CONNEXION_REUSSIE", "jtremblay\nlocale", "", "", "");
        MaillonJournalAcces.Contenu dansLaMethode = new MaillonJournalAcces.Contenu("CONNEXION_REUSSIE", "jtremblay", "locale\n", "", "");

        // Act
        MaillonJournalAcces maillon = MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, dansLeSujet, EMPREINTE);

        // Assert
        assertThat(maillon.empreinte()).isNotEqualTo(MaillonJournalAcces.suivant(TeteJournalAcces.INITIALE, LE, dansLaMethode, EMPREINTE)
                .empreinte());
    }

    static Stream<Arguments> horodatages() {
        return Stream.of(
                Arguments.of(Optional.empty(), LE.plusNanos(1_500), LE.plusNanos(1_000)),
                Arguments.of(Optional.of(LE.minusSeconds(1)), LE, LE),
                Arguments.of(Optional.of(LE), LE, LE.plusNanos(1_000)),
                Arguments.of(Optional.of(LE.plusSeconds(2)), LE, LE.plusSeconds(2).plusNanos(1_000)));
    }

    @ParameterizedTest
    @MethodSource("horodatages")
    void doitHorodaterStrictementApresLaTeteALaMicroseconde(Optional<Instant> tete, Instant maintenant, Instant attendu) {
        // Act
        Instant horodatage = MaillonJournalAcces.horodatageApres(tete, maintenant);

        // Assert
        assertThat(horodatage).isEqualTo(attendu);
    }
}
