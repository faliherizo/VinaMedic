package ca.vinaitsolution.vinamedic.parcours.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.AnnulationImpossible;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.ChronologieInvalide;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourAnnule;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourClos;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.parcours.doublure.ParcoursFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Invariants du séjour (ST-01 ; ST-04, règles 1 et 5) : admission d'abord, chronologie croissante, annulations marquées. */
class ParcoursDomaineTest {

    private static final LocalDateTime ADMISSION = ParcoursFabrique.ADMISSION;
    private final Sejour sejour = ParcoursFabrique.sejour(new LocataireId(UUID.randomUUID()),
            new InstallationRef(UUID.randomUUID()), "V-1001");

    @Test
    void doitOuvrirLeSejourParUneAdmission() {
        // Act
        Sejour.Historique historique = sejour.historique();

        // Assert
        assertThat(historique.mouvements()).singleElement().extracting(Mouvement::nature).isEqualTo(NatureMouvement.ADMISSION);
        assertThat(sejour.sortie()).isEmpty();
        assertThat(sejour.localisation()).contains(historique.mouvements().getFirst().unite());
    }

    @Test
    void doitForcerLaNatureAdmissionDuPremierMouvement() {
        // Arrange
        Mouvement transfert = new Mouvement(new UniteRef(UUID.randomUUID()), ADMISSION, NatureMouvement.TRANSFERT);

        // Act
        Sejour admis = Sejour.admettre(new SejourId(UUID.randomUUID()), new LocataireId(UUID.randomUUID()),
                sejour.contexte(), transfert);

        // Assert
        assertThat(admis.historique().mouvements().getFirst().nature()).isEqualTo(NatureMouvement.ADMISSION);
    }

    @Test
    void doitAjouterUnTransfertALaSuiteDeLAdmission() {
        // Arrange
        UniteRef unite = new UniteRef(UUID.randomUUID());

        // Act
        sejour.transferer(unite, ADMISSION.plusHours(4));

        // Assert
        assertThat(sejour.historique().mouvements()).hasSize(2).last()
                .isEqualTo(new Mouvement(unite, ADMISSION.plusHours(4), NatureMouvement.TRANSFERT));
    }

    @Test
    void doitAccepterUnTransfertAuMemeMomentQueLeDernierMouvement() {
        // Act
        sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION);

        // Assert
        assertThat(sejour.historique().mouvements()).hasSize(2);
    }

    @Test
    void doitRefuserUnTransfertAnterieurAuDernierMouvement() {
        // Act & Assert
        assertThatExceptionOfType(ChronologieInvalide.class)
                .isThrownBy(() -> sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.minusMinutes(1)));
    }

    @Test
    void doitClorePuisRefuserToutMouvement() {
        // Arrange
        sejour.sortir(ADMISSION.plusDays(2));

        // Act & Assert
        assertThatExceptionOfType(SejourClos.class)
                .isThrownBy(() -> sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.plusDays(3)));
    }

    @Test
    void doitRefuserUneSecondeSortie() {
        // Arrange
        sejour.sortir(ADMISSION.plusDays(2));

        // Act & Assert
        assertThatExceptionOfType(SejourClos.class).isThrownBy(() -> sejour.sortir(ADMISSION.plusDays(3)));
    }

    @Test
    void doitRefuserUneSortieAnterieureAuDernierMouvement() {
        // Act & Assert
        assertThatExceptionOfType(ChronologieInvalide.class).isThrownBy(() -> sejour.sortir(ADMISSION.minusDays(1)));
    }

    @Test
    void doitConsignerLaSortieCommeUnMouvementDansLaDerniereUnite() {
        // Arrange
        UniteRef medecine = new UniteRef(UUID.randomUUID());
        sejour.transferer(medecine, ADMISSION.plusHours(4));

        // Act
        sejour.sortir(ADMISSION.plusDays(2));

        // Assert
        assertThat(sejour.sortie()).contains(ADMISSION.plusDays(2));
        assertThat(sejour.localisation()).isEmpty();
        assertThat(sejour.historique().mouvements()).last()
                .isEqualTo(new Mouvement(medecine, ADMISSION.plusDays(2), NatureMouvement.SORTIE));
    }

    @Test
    void doitAnnulerLeDernierTransfertSansLEffacer() {
        // Arrange
        UniteRef medecine = new UniteRef(UUID.randomUUID());
        sejour.transferer(medecine, ADMISSION.plusHours(4));

        // Act
        sejour.annuler(NatureMouvement.TRANSFERT, ADMISSION.plusHours(5));

        // Assert
        assertThat(sejour.historique().mouvements()).last()
                .isEqualTo(new Mouvement(medecine, ADMISSION.plusHours(4), NatureMouvement.TRANSFERT,
                        Optional.of(ADMISSION.plusHours(5))));
        assertThat(sejour.localisation()).contains(sejour.historique().mouvements().getFirst().unite());
    }

    @Test
    void doitRouvrirLeSejourALAnnulationDeLaSortie() {
        // Arrange
        sejour.sortir(ADMISSION.plusDays(2));
        sejour.annuler(NatureMouvement.SORTIE, ADMISSION.plusDays(2).plusHours(1));

        // Act
        sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.plusDays(3));

        // Assert
        assertThat(sejour.sortie()).isEmpty();
        assertThat(sejour.historique().mouvements()).extracting(Mouvement::nature, Mouvement::estEffectif).containsExactly(
                tuple(NatureMouvement.ADMISSION, true), tuple(NatureMouvement.SORTIE, false),
                tuple(NatureMouvement.TRANSFERT, true));
    }

    @Test
    void doitIgnorerLeTransfertAnnulePourLaChronologie() {
        // Arrange
        sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.plusHours(6));
        sejour.annuler(NatureMouvement.TRANSFERT, ADMISSION.plusHours(7));

        // Act
        sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.plusHours(2));

        // Assert
        assertThat(sejour.historique().mouvements()).hasSize(3);
    }

    @ParameterizedTest(name = "annuler {0}")
    @EnumSource(value = NatureMouvement.class, names = {"TRANSFERT", "SORTIE"})
    void doitRefuserDAnnulerUnMouvementQuiNEstPasLeDernierEffectif(NatureMouvement nature) {
        // Act & Assert
        assertThatExceptionOfType(AnnulationImpossible.class).isThrownBy(() -> sejour.annuler(nature, ADMISSION.plusHours(1)))
                .extracting(AnnulationImpossible::code).isEqualTo("parcours.annulation-impossible");
    }

    @Test
    void doitRefuserDAnnulerUnTransfertSuiviDUneSortie() {
        // Arrange
        sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.plusHours(4));
        sejour.sortir(ADMISSION.plusDays(1));

        // Act & Assert
        assertThatExceptionOfType(AnnulationImpossible.class)
                .isThrownBy(() -> sejour.annuler(NatureMouvement.TRANSFERT, ADMISSION.plusDays(2)));
    }

    @Test
    void doitRefuserUnHistoriqueSansMouvement() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Sejour.Historique(List.of()));
    }

    @Test
    void doitRefuserUnHistoriqueQuiNeCommencePasParUneAdmission() {
        // Arrange
        List<Mouvement> mouvements = List.of(new Mouvement(new UniteRef(UUID.randomUUID()), ADMISSION,
                NatureMouvement.TRANSFERT));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Sejour.Historique(mouvements));
    }

    @Test
    void doitAnnulerLeSejourEntierALAnnulationDeSonAdmission() {
        // Act
        sejour.annuler(NatureMouvement.ADMISSION, ADMISSION.plusHours(1));

        // Assert
        assertThat(sejour.estAnnule()).isTrue();
        assertThat(sejour.localisation()).isEmpty();
        assertThat(sejour.sortie()).isEmpty();
        assertThat(sejour.historique().mouvements()).singleElement().extracting(Mouvement::annuleLe)
                .isEqualTo(Optional.of(ADMISSION.plusHours(1)));
    }

    @Test
    void doitAnnulerLAdmissionUneFoisLeTransfertAnnule() {
        // Arrange
        sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.plusHours(4));
        sejour.annuler(NatureMouvement.TRANSFERT, ADMISSION.plusHours(5));

        // Act
        sejour.annuler(NatureMouvement.ADMISSION, ADMISSION.plusHours(6));

        // Assert
        assertThat(sejour.estAnnule()).isTrue();
        assertThat(sejour.historique().mouvements()).noneMatch(Mouvement::estEffectif);
    }

    @Test
    void doitRefuserDAnnulerLAdmissionDUnSejourQuiADejaBouge() {
        // Arrange
        sejour.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.plusHours(4));

        // Act & Assert
        assertThatExceptionOfType(AnnulationImpossible.class)
                .isThrownBy(() -> sejour.annuler(NatureMouvement.ADMISSION, ADMISSION.plusHours(5)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("evenementsApresAnnulation")
    void doitRefuserToutEvenementAUnSejourAnnule(String evenement, Consumer<Sejour> action) {
        // Arrange
        sejour.annuler(NatureMouvement.ADMISSION, ADMISSION.plusHours(1));

        // Act & Assert
        assertThatExceptionOfType(SejourAnnule.class).isThrownBy(() -> action.accept(sejour))
                .extracting(SejourAnnule::code).isEqualTo("parcours.sejour.annule");
    }

    static Stream<Arguments> evenementsApresAnnulation() {
        Consumer<Sejour> transfert = annule -> annule.transferer(new UniteRef(UUID.randomUUID()), ADMISSION.plusDays(1));
        Consumer<Sejour> sortie = annule -> annule.sortir(ADMISSION.plusDays(1));
        Consumer<Sejour> annulation = annule -> annule.annuler(NatureMouvement.ADMISSION, ADMISSION.plusDays(1));
        return Stream.of(Arguments.of("transfert", transfert), Arguments.of("sortie", sortie), Arguments.of("seconde annulation", annulation));
    }

    @Test
    void doitReconstituerUnSejourAnnule() {
        // Arrange
        List<Mouvement> mouvements = List.of(new Mouvement(new UniteRef(UUID.randomUUID()), ADMISSION,
                NatureMouvement.ADMISSION, Optional.of(ADMISSION.plusHours(1))));

        // Act
        Sejour.Historique historique = new Sejour.Historique(mouvements);

        // Assert
        assertThat(historique.mouvements()).isEqualTo(mouvements);
    }

    @Test
    void doitRefuserUnHistoriqueDontLAdmissionAnnuleeEstSuivieDUnMouvementEffectif() {
        // Arrange
        List<Mouvement> mouvements = List.of(new Mouvement(new UniteRef(UUID.randomUUID()), ADMISSION,
                NatureMouvement.ADMISSION, Optional.of(ADMISSION.plusHours(1))),
                new Mouvement(new UniteRef(UUID.randomUUID()), ADMISSION.plusHours(2), NatureMouvement.TRANSFERT));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Sejour.Historique(mouvements));
    }

    @ParameterizedTest
    @MethodSource("constructionsIncompletes")
    void doitExigerChaqueElement(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> constructionsIncompletes() {
        Sejour sejour = ParcoursFabrique.sejour(new LocataireId(UUID.randomUUID()), new InstallationRef(UUID.randomUUID()),
                "V-1");
        Sejour.Historique historique = sejour.historique();
        ContexteSejour contexte = sejour.contexte();
        UniteRef unite = new UniteRef(UUID.randomUUID());
        return Stream.of(
                () -> new Sejour(null, sejour.locataire(), contexte, historique),
                () -> new Sejour(sejour.id(), null, contexte, historique),
                () -> new Sejour(sejour.id(), sejour.locataire(), null, historique),
                () -> new ContexteSejour(null, contexte.installation(), contexte.numero()),
                () -> new ContexteSejour(contexte.patient(), null, contexte.numero()),
                () -> new ContexteSejour(contexte.patient(), contexte.installation(), null),
                () -> new Mouvement(null, ADMISSION, NatureMouvement.ADMISSION),
                () -> new Mouvement(unite, null, NatureMouvement.ADMISSION),
                () -> new Mouvement(unite, ADMISSION, null),
                () -> new Mouvement(unite, ADMISSION, NatureMouvement.ADMISSION, null),
                () -> new PatientRef(null),
                () -> new InstallationRef(null),
                () -> new UniteRef(null),
                () -> new SejourId(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"V 1001", "V-1234567890123456789012345678901", "é"})
    void doitRefuserUnNumeroDeVisiteInvalide(String valeur) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroVisite(valeur))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("numeroVisite", "parcours.sejour.numero-invalide"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "V-1001", "123456789012345678901234567890"})
    void doitAccepterUnNumeroDeVisiteImprimable(String valeur) {
        // Act
        NumeroVisite numero = new NumeroVisite(valeur);

        // Assert
        assertThat(numero.valeur()).isEqualTo(valeur);
    }
}
