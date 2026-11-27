package ca.vinaitsolution.vinamedic.patient.application;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.commande.CreerPatientCommande;
import ca.vinaitsolution.vinamedic.patient.application.commande.gestionnaire.CreerPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.requete.LireParametresPatientRequete;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.LireParametresPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.validator.CreerPatientValidator;
import ca.vinaitsolution.vinamedic.patient.application.validator.SexeValidator;
import ca.vinaitsolution.vinamedic.patient.application.vue.ParametresPatientVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.SexeRef;
import ca.vinaitsolution.vinamedic.patient.doublure.CataloguesPatientFixes;
import ca.vinaitsolution.vinamedic.patient.doublure.ChiffrementIdentifiantsFactice;
import ca.vinaitsolution.vinamedic.patient.doublure.InstallationsPatientMemoire;
import ca.vinaitsolution.vinamedic.patient.doublure.PatientRepositoryMemoire;
import ca.vinaitsolution.vinamedic.patient.doublure.TypesIdentifiantPatientMemoire;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** Sexe saisi ou transmis, catalogue désigné (ST-13 bis : CA-1 à CA-4 ; règles 1 à 3). */
class SexePatientTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-19");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final CataloguesPatientFixes catalogues = new CataloguesPatientFixes();
    private final PatientRepositoryMemoire patients = new PatientRepositoryMemoire();
    private final CreerPatientGestionnaire creation = new CreerPatientGestionnaire(new CreerPatientValidator(
            new TypesIdentifiantPatientMemoire(), new InstallationsPatientMemoire(), horloge(), new SexeValidator(catalogues, catalogues)),
            new ChiffrementIdentifiantsFactice(), patients, UUID::randomUUID);
    private final LireParametresPatientGestionnaire lecture = new LireParametresPatientGestionnaire(catalogues, catalogues);
    private UUID sexes;
    private UUID feminin;
    private UUID retire;

    @BeforeEach
    void configurer() {
        sexes = catalogues.catalogue("sexe");
        feminin = catalogues.valeur(sexes, "F", true);
        retire = catalogues.valeur(sexes, "ANCIEN", false);
        catalogues.correspondance(sexes, "CLINIBASE", "F", feminin);
    }

    @Test
    void doitCreerUnePatienteAvecLeSexeChoisi() {
        // Arrange
        catalogues.designer(SexeValidator.ROLE_SEXE, sexes);

        // Act
        creation.traiter(commande(new CreerPatientCommande.Choisi(feminin)));

        // Assert
        assertThat(patients.patients()).singleElement().extracting(patient -> patient.etatCivil().sexe())
                .isEqualTo(Optional.of(new SexeRef(feminin)));
    }

    @Test
    void doitRefuserUnSexeHorsDuCatalogue() {
        // Arrange
        catalogues.designer(SexeValidator.ROLE_SEXE, sexes);

        // Act
        List<ErreurChamp> inconnu = erreurs(() -> creation.traiter(commande(new CreerPatientCommande.Choisi(UUID.randomUUID()))));

        // Assert
        assertThat(inconnu).containsExactly(new ErreurChamp("sexe", "patient.sexe-inconnu"));
    }

    @Test
    void doitRefuserUnSexeQuiNEstPlusEnVigueur() {
        // Arrange
        catalogues.designer(SexeValidator.ROLE_SEXE, sexes);

        // Act
        List<ErreurChamp> erreurs = erreurs(() -> creation.traiter(commande(new CreerPatientCommande.Choisi(retire))));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("sexe", "patient.sexe-inconnu"));
    }

    @Test
    void doitRefuserUnSexeChoisiSansCatalogueDesigne() {
        // Act
        List<ErreurChamp> erreurs = erreurs(() -> creation.traiter(commande(new CreerPatientCommande.Choisi(feminin))));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("sexe", "patient.sexe-inconnu"));
    }

    @Test
    void doitTraduireLeSexeTransmisParLaCorrespondance() {
        // Arrange
        catalogues.designer(SexeValidator.ROLE_SEXE, sexes);

        // Act
        creation.traiter(commande(new CreerPatientCommande.Transmis("CLINIBASE", "F")));

        // Assert
        assertThat(patients.patients()).singleElement().extracting(patient -> patient.etatCivil().sexe())
                .isEqualTo(Optional.of(new SexeRef(feminin)));
    }

    @Test
    void doitRefuserUnSexeTransmisSansCorrespondance() {
        // Arrange
        catalogues.designer(SexeValidator.ROLE_SEXE, sexes);

        // Act
        List<ErreurChamp> erreurs = erreurs(() -> creation.traiter(commande(new CreerPatientCommande.Transmis("SICHELD", "F"))));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("sexe", "patient.sexe-sans-correspondance"));
    }

    @Test
    void doitIgnorerUnSexeTransmisSansCatalogueDesigne() {
        // Act
        creation.traiter(commande(new CreerPatientCommande.Transmis("CLINIBASE", "F")));

        // Assert
        assertThat(patients.patients()).singleElement().extracting(patient -> patient.etatCivil().sexe()).isEqualTo(Optional.empty());
    }

    @Test
    void doitExigerUnSexeEventuel() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new CreerPatientCommande(locataire, "Tremblay", "Jeanne",
                LocalDate.parse("1985-04-12"), List.of(), null));
    }

    @Test
    void doitProposerLesValeursDuCatalogueDesigne() {
        // Arrange
        catalogues.designer(SexeValidator.ROLE_SEXE, sexes);

        // Act
        ParametresPatientVue vue = lecture.traiter(new LireParametresPatientRequete(locataire));

        // Assert
        assertThat(vue.catalogueSexesId()).contains(sexes);
        assertThat(vue.catalogues()).singleElement().extracting(catalogue -> catalogue.code()).isEqualTo("sexe");
        assertThat(vue.sexes()).extracting(ValeurCatalogueVue::code).containsExactly("F", "ANCIEN");
    }

    @Test
    void doitNeRienProposerSansDesignation() {
        // Act
        ParametresPatientVue vue = lecture.traiter(new LireParametresPatientRequete(locataire));

        // Assert
        assertThat(vue.catalogueSexesId()).isEmpty();
        assertThat(vue.sexes()).isEmpty();
    }

    private CreerPatientCommande commande(CreerPatientCommande.Sexe sexe) {
        return new CreerPatientCommande(locataire, "Tremblay", "Jeanne", LocalDate.parse("1985-04-12"), List.of(), Optional.of(sexe));
    }

    private static List<ErreurChamp> erreurs(ThrowingCallable action) {
        return catchThrowableOfType(ValidationEchouee.class, action).erreurs();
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
