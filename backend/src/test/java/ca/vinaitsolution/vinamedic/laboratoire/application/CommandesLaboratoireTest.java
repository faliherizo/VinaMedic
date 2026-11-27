package ca.vinaitsolution.vinamedic.laboratoire.application;

import java.util.Set;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.PatientsConnus;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.DesignerParametresLaboratoireCommande;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.RecevoirResultatCommande;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire.DesignerParametresLaboratoireGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire.RecevoirResultatGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire.TraductionResultatGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.LireParametresLaboratoireRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.ListerResultatsRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.LireParametresLaboratoireGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.ListerResultatsGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ParametresLaboratoireVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.evenement.ResultatRecu;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrectionAttendue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ParametresIncomplets;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CodesObservation;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.CataloguesFixes;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireMemoire;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Réception, traduction et paramètres du laboratoire avec des doublures (ST-01 bis, règles 1, 2, 5, 6 ; CA-1 à CA-4, CA-6). */
class CommandesLaboratoireTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-02T13:31:00Z");
    private static final LocalDateTime PRELEVEMENT = LocalDateTime.parse("2026-11-02T07:00");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final String patient = UUID.randomUUID().toString();
    private final LaboratoireMemoire memoire = new LaboratoireMemoire();
    private final CataloguesFixes catalogues = new CataloguesFixes();
    private final UUID resultatCree = UUID.randomUUID();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final RecevoirResultatGestionnaire reception = new RecevoirResultatGestionnaire(memoire,
            new TraductionResultatGestionnaire(memoire, catalogues),
            new RecevoirResultatGestionnaire.Services(() -> resultatCree, horloge(), publies::add));
    private final DesignerParametresLaboratoireGestionnaire designation =
            new DesignerParametresLaboratoireGestionnaire(memoire, catalogues);
    private UUID specimens;
    private UUID organismes;
    private final UUID hemoculture = UUID.randomUUID();
    private final UUID sarm = UUID.randomUUID();
    private final UUID erv = UUID.randomUUID();

    @BeforeEach
    void configurer() {
        specimens = catalogues.catalogue("type-specimen");
        organismes = catalogues.catalogue("organisme");
        catalogues.correspondance(specimens, "BC", hemoculture);
        catalogues.correspondance(organismes, "MRSA", sarm);
        catalogues.correspondance(organismes, "VRE", erv);
        memoire.enregistrer(new ParametresLaboratoire(locataire, new ParametresLaboratoire.Designation(
                Optional.of(new CatalogueRef(specimens)), Optional.of(new CatalogueRef(organismes)),
                new CodesObservation(List.of("11475-1")))));
    }

    @Test
    void doitCreerLeResultatAvecSesValeursTraduites() {
        // Act
        reception.traiter(commande("PRELIMINAIRE", "BC", observation("MRSA"), new ResultatRecuVue.Observation("GRAM", "GPC")));

        // Assert
        assertThat(publies).containsExactly(new ResultatRecu(locataire, resultatCree, UUID.fromString(patient), Optional.empty(),
                hemoculture, List.of(sarm), PRELEVEMENT));
        assertThat(resultat()).satisfies(resultat -> {
            assertThat(resultat.id().valeur()).isEqualTo(resultatCree);
            assertThat(resultat.rattachement().patient().valeur()).hasToString(patient);
            assertThat(resultat.rattachement().origine()).isEqualTo(new OrigineResultat("SIL-P", "L-1"));
            assertThat(resultat.versions()).containsExactly(new VersionResultat(StatutResultat.PRELIMINAIRE,
                    Optional.empty(), new VersionResultat.Constats(new ValeurRef(hemoculture), PRELEVEMENT,
                    List.of(new ValeurRef(sarm))), MAINTENANT));
        });
    }

    @Test
    void doitRattacherLeResultatAuSejourTransmis() {
        // Arrange
        String sejour = UUID.randomUUID().toString();

        // Act
        reception.traiter(new RecevoirResultatCommande(locataire, new ResultatRecuVue(patient, Optional.of(sejour), "SIL-P",
                "L-1", "FINAL", "BC", PRELEVEMENT, List.of())));

        // Assert
        assertThat(resultat().courante().sejour()).contains(new SejourRef(UUID.fromString(sejour)));
        assertThat(resultat().courante().constats().organismes()).isEmpty();
    }

    @Test
    void doitRetenirUneSeuleFoisUnOrganismeTransmisDeuxFois() {
        // Act
        reception.traiter(commande("FINAL", "BC", observation("MRSA"), observation("VRE"), observation("MRSA")));

        // Assert
        assertThat(resultat().courante().constats().organismes()).containsExactly(new ValeurRef(sarm), new ValeurRef(erv));
    }

    @Test
    void doitAjouterUneVersionALaCorrection() {
        // Arrange
        reception.traiter(commande("FINAL", "BC", observation("MRSA")));

        // Act
        reception.traiter(commande("CORRIGE", "BC", observation("VRE")));

        // Assert
        assertThat(resultat().versions()).extracting(VersionResultat::statut)
                .containsExactly(StatutResultat.FINAL, StatutResultat.CORRIGE);
        assertThat(resultat().courante().constats().organismes()).containsExactly(new ValeurRef(erv));
    }

    @Test
    void doitRefuserUnPreliminaireApresUnFinal() {
        // Arrange
        reception.traiter(commande("FINAL", "BC"));
        RecevoirResultatCommande preliminaire = commande("PRELIMINAIRE", "BC");

        // Act & Assert
        assertThatExceptionOfType(CorrectionAttendue.class).isThrownBy(() -> reception.traiter(preliminaire));
    }

    @Test
    void doitRefuserUnSpecimenSansCorrespondance() {
        // Arrange
        RecevoirResultatCommande commande = commande("FINAL", "URINE");

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceAbsente.class).isThrownBy(() -> reception.traiter(commande))
                .extracting(CorrespondanceAbsente::code).isEqualTo(CorrespondanceAbsente.SPECIMEN);
    }

    @Test
    void doitRefuserUnOrganismeSansCorrespondanceSansRienEnregistrer() {
        // Arrange
        RecevoirResultatCommande commande = commande("FINAL", "BC", observation("XYZ"));

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceAbsente.class).isThrownBy(() -> reception.traiter(commande))
                .extracting(CorrespondanceAbsente::code).isEqualTo(CorrespondanceAbsente.ORGANISME);
    }

    @Test
    void doitExigerLeCatalogueDesOrganismesQuandUnOrganismeEstTransmis() {
        // Arrange
        memoire.enregistrer(new ParametresLaboratoire(locataire, new ParametresLaboratoire.Designation(
                Optional.of(new CatalogueRef(specimens)), Optional.empty(), new CodesObservation(List.of("11475-1")))));
        RecevoirResultatCommande commande = commande("FINAL", "BC", observation("MRSA"));

        // Act & Assert
        assertThatExceptionOfType(ParametresIncomplets.class).isThrownBy(() -> reception.traiter(commande));
    }

    @Test
    void doitAccepterUneCultureNegativeSansCatalogueDesOrganismes() {
        // Arrange
        memoire.enregistrer(new ParametresLaboratoire(locataire, new ParametresLaboratoire.Designation(
                Optional.of(new CatalogueRef(specimens)), Optional.empty(), CodesObservation.aucun())));

        // Act
        reception.traiter(commande("FINAL", "BC", observation("MRSA")));

        // Assert
        assertThat(resultat().courante().constats().organismes()).isEmpty();
    }

    @Test
    void doitDesignerLesCataloguesEtLesCodesDuTenant() {
        // Act
        designation.traiter(new DesignerParametresLaboratoireCommande(locataire, Optional.of(organismes),
                Optional.empty(), List.of("ORG", "600-7")));

        // Assert
        assertThat(memoire.charger(locataire).designation()).isEqualTo(new ParametresLaboratoire.Designation(
                Optional.of(new CatalogueRef(organismes)), Optional.empty(), new CodesObservation(List.of("ORG", "600-7"))));
    }

    @Test
    void doitRefuserDesCataloguesInconnusDuTenant() {
        // Arrange
        DesignerParametresLaboratoireCommande commande = new DesignerParametresLaboratoireCommande(locataire,
                Optional.of(UUID.randomUUID()), Optional.of(UUID.randomUUID()), List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> designation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST).containsExactly(
                        new ErreurChamp("catalogueSpecimensId", "laboratoire.parametres.catalogue-inconnu"),
                        new ErreurChamp("catalogueOrganismesId", "laboratoire.parametres.catalogue-inconnu"));
    }

    @Test
    void doitRefuserDesCodesDObservationInvalidesSansRienEnregistrer() {
        // Arrange
        DesignerParametresLaboratoireCommande commande = new DesignerParametresLaboratoireCommande(locataire,
                Optional.empty(), Optional.empty(), List.of("ORG", "ORG"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> designation.traiter(commande));
    }

    @Test
    void doitLireLesParametresEtLesCataloguesProposes() {
        // Arrange
        LireParametresLaboratoireGestionnaire lecture = new LireParametresLaboratoireGestionnaire(memoire, catalogues);

        // Act
        ParametresLaboratoireVue vue = lecture.traiter(new LireParametresLaboratoireRequete(locataire));

        // Assert
        assertThat(vue.catalogueSpecimensId()).contains(specimens);
        assertThat(vue.catalogueOrganismesId()).contains(organismes);
        assertThat(vue.codesObservationOrganisme()).containsExactly("11475-1");
        assertThat(vue.catalogues()).extracting(catalogue -> catalogue.code()).containsExactly("type-specimen", "organisme");
    }

    @Test
    void doitRefuserLesResultatsDUnPatientInconnuDuTenant() {
        // Arrange
        ListerResultatsGestionnaire liste = new ListerResultatsGestionnaire(memoire, new PatientsConnus(Set.of()));
        ListerResultatsRequete requete = new ListerResultatsRequete(locataire, UUID.fromString(patient), new Pagination(1, 20));

        // Act & Assert
        assertThatExceptionOfType(PatientInconnu.class).isThrownBy(() -> liste.traiter(requete));
    }

    @Test
    void doitListerLesResultatsDuPatient() {
        // Arrange
        reception.traiter(commande("FINAL", "BC", observation("MRSA")));
        ListerResultatsGestionnaire liste = new ListerResultatsGestionnaire(memoire, new PatientsConnus(Set.of(patient)));

        // Act
        Page<ResultatVue> page = liste.traiter(new ListerResultatsRequete(locataire, UUID.fromString(patient),
                new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.identifiantSource()).isEqualTo("L-1");
            assertThat(vue.versions()).singleElement().extracting(ResultatVue.VersionVue::organismeIds)
                    .isEqualTo(List.of(sarm));
        });
    }

    private Resultat resultat() {
        return memoire.parOrigine(locataire, new OrigineResultat("SIL-P", "L-1")).orElseThrow();
    }

    private RecevoirResultatCommande commande(String statut, String specimen, ResultatRecuVue.Observation... observations) {
        return new RecevoirResultatCommande(locataire, new ResultatRecuVue(patient, Optional.empty(), "SIL-P", "L-1", statut,
                specimen, PRELEVEMENT, List.of(observations)));
    }

    private static ResultatRecuVue.Observation observation(String organisme) {
        return new ResultatRecuVue.Observation("11475-1", organisme);
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return MAINTENANT;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-02");
            }
        };
    }
}
