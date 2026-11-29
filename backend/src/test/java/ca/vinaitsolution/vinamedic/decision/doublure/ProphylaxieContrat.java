package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresChirurgies;
import ca.vinaitsolution.vinamedic.decision.application.port.ActesChirurgicaux;
import ca.vinaitsolution.vinamedic.decision.application.port.ChirurgieLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.LotCasChirurgicauxVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ChirurgieIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Contrat des ports des cas chirurgicaux (VM-11), exécuté contre la doublure en mémoire et contre les adaptateurs PostgreSQL (LSP) :
 * tenant cloisonné, annulation conditionnelle à la version lue, chirurgies annulées jamais jugées, tris et bornes.
 */
public interface ProphylaxieContrat {

    /** Écriture des cas. */
    ChirurgieRepository chirurgies();

    /** Lecture des cas (liste, un cas). */
    ChirurgieLecture lecture();

    /** Chirurgies jugées (contexte du dépistage, période de la conformité). */
    ActesChirurgicaux actes();

    /** Jour de référence des essais (le jour de l'horloge pour l'adaptateur). */
    LocalDate aujourdhui();

    private Chirurgie saisir(LocataireId locataire, PatientRef patient, LocalDateTime incision) {
        Chirurgie chirurgie = new Chirurgie(new Chirurgie.Identite(new ChirurgieId(UUID.randomUUID()), locataire, patient),
                new Chirurgie.Faits("ORTHO-PTH", incision, incision.plusHours(2), Chirurgie.SAISIE), new Chirurgie.Enregistrement(
                        new Signature(new Acteur("saisisseur"), maintenant()), Optional.empty(),
                        Revision.initiale(new Acteur("saisisseur"), maintenant())));
        chirurgies().ajouter(chirurgie);
        return chirurgie;
    }

    private static Instant maintenant() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    private static Modification modification(VersionAgregat version) {
        return new Modification(version, new Acteur("annuleur"), maintenant());
    }

    @Test
    default void doitRelireLeCasSaisiDansSonSeulTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Chirurgie saisie = saisir(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().minusDays(1).atTime(8, 0));

        // Act
        Optional<Chirurgie> relue = chirurgies().parId(locataire, saisie.id());

        // Assert
        assertThat(relue).hasValueSatisfying(chirurgie -> {
            assertThat(chirurgie.acte()).isEqualTo(saisie.acte());
            assertThat(chirurgie.saisie().par()).isEqualTo(new Acteur("saisisseur"));
            assertThat(chirurgie.annulation()).isEmpty();
            assertThat(chirurgie.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        });
        assertThat(chirurgies().parId(new LocataireId(UUID.randomUUID()), saisie.id())).isEmpty();
        assertThat(lecture().lire(new LocataireId(UUID.randomUUID()), saisie.id())).isEmpty();
    }

    @Test
    default void doitAnnulerSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Chirurgie saisie = saisir(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().atTime(7, 0));
        Chirurgie lue = chirurgies().parId(locataire, saisie.id()).orElseThrow();
        lue.annuler("Mauvais usager", modification(VersionAgregat.INITIALE));

        // Act
        chirurgies().annuler(lue);

        // Assert
        assertThat(lecture().lire(locataire, saisie.id())).hasValueSatisfying(vue -> {
            assertThat(vue.estAnnulee()).isTrue();
            assertThat(vue.motifAnnulation()).contains("Mauvais usager");
            assertThat(vue.version()).isEqualTo(1);
        });
    }

    @Test
    default void doitRefuserUneAnnulationSurUneVersionDepasseeEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Chirurgie saisie = saisir(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().atTime(7, 0));
        Chirurgie premiere = chirurgies().parId(locataire, saisie.id()).orElseThrow();
        Chirurgie seconde = chirurgies().parId(locataire, saisie.id()).orElseThrow();
        premiere.annuler("Mauvais usager", modification(VersionAgregat.INITIALE));
        chirurgies().annuler(premiere);
        seconde.annuler("Doublon", modification(VersionAgregat.INITIALE));

        // Act & Assert
        assertThatThrownBy(() -> chirurgies().annuler(seconde)).isInstanceOfSatisfying(ModificationConcurrente.class,
                erreur -> assertThat(erreur.sujetAuteur()).contains("annuleur"));
    }

    @Test
    default void doitTenirPourIntrouvableLAnnulationDUnCasInconnu() {
        // Arrange
        Chirurgie inconnue = ProphylaxieFabrique.chirurgie(new LocataireId(UUID.randomUUID()), new PatientRef(UUID.randomUUID()));
        inconnue.annuler("Erreur", modification(VersionAgregat.INITIALE));

        // Act & Assert
        assertThatThrownBy(() -> chirurgies().annuler(inconnue)).isInstanceOf(ChirurgieIntrouvable.class);
    }

    @Test
    default void doitListerParUsagerEtPeriodeDeLIncisionLaPlusRecente() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Chirurgie ancienne = saisir(locataire, patient, aujourdhui().minusDays(10).atTime(8, 0));
        Chirurgie recente = saisir(locataire, patient, aujourdhui().minusDays(1).atTime(8, 0));
        saisir(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().minusDays(1).atTime(9, 0));
        CriteresChirurgies criteres = new CriteresChirurgies(Optional.of(patient), Optional.empty(), Optional.empty(),
                new Pagination(1, 1));

        // Act
        Page<ChirurgieVue> page = lecture().lister(locataire, criteres);

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(ChirurgieVue::id).containsExactly(recente.id().valeur());
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.saisiePar()).contains("saisisseur");
            assertThat(vue.source()).isEqualTo(Chirurgie.SAISIE);
            assertThat(vue.annuleeLe()).isEmpty();
        });
        assertThat(lecture().lister(locataire, new CriteresChirurgies(Optional.empty(), Optional.of(aujourdhui().minusDays(10)),
                Optional.of(aujourdhui().minusDays(10)), new Pagination(1, 10))).elements()).extracting(ChirurgieVue::id)
                .containsExactly(ancienne.id().valeur());
    }

    @Test
    default void doitNeJugerQueLesChirurgiesNonAnnuleesDeLUsagerDansLaFenetre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Chirurgie retenue = saisir(locataire, patient, aujourdhui().minusDays(2).atTime(8, 0));
        saisir(locataire, patient, aujourdhui().minusDays(40).atTime(8, 0));
        saisir(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().minusDays(2).atTime(8, 0));
        Chirurgie annulee = saisir(locataire, patient, aujourdhui().minusDays(1).atTime(8, 0));
        annulee.annuler("Erreur", modification(VersionAgregat.INITIALE));
        chirurgies().annuler(annulee);

        // Act
        List<ActeChirurgical> actes = actes().recents(locataire, patient, aujourdhui().minusDays(30), aujourdhui());

        // Assert
        assertThat(actes).containsExactly(retenue.acte());
    }

    @Test
    default void doitRendreLaPeriodeParIncisionCroissanteEtSignalerUnDepassement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Chirurgie premiere = saisir(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().minusDays(3).atTime(8, 0));
        Chirurgie deuxieme = saisir(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().minusDays(2).atTime(8, 0));
        saisir(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().minusDays(1).atTime(8, 0));

        // Act
        LotCasChirurgicauxVue lot = actes().dansLaPeriode(locataire, aujourdhui().minusDays(5), aujourdhui(), 2);

        // Assert
        assertThat(lot.depasse()).isTrue();
        assertThat(lot.elements()).extracting(LotCasChirurgicauxVue.CasChirurgical::id)
                .containsExactly(premiere.id().valeur(), deuxieme.id().valeur());
        assertThat(actes().dansLaPeriode(locataire, aujourdhui().minusDays(5), aujourdhui(), 3).depasse()).isFalse();
    }
}
