package ca.vinaitsolution.vinamedic.parcours.application;

import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresSejours;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejourLecture;
import ca.vinaitsolution.vinamedic.patient.doublure.CataloguesPatientFixes;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.TraductionCliniqueGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AnnulationVue;
import ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire.AnnulerGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.commande.AnnulerCommande;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.commande.AdmettreCommande;
import ca.vinaitsolution.vinamedic.parcours.application.commande.PasserCommande;
import ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire.AdmettreGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire.PasserGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.requete.ListerSejoursRequete;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.ListerSejoursGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PassageVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.evenement.MouvementEnregistre;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourIntrouvable;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejourRepositoryMemoire;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Admission, transfert, sortie et annulation par les cas d'utilisation du parcours (ST-01 : A01 à A03 ; ST-04 : A12, A13, portée). */
class CommandesParcoursTest {

    private static final TraductionCliniqueGestionnaire TRADUCTION = new TraductionCliniqueGestionnaire(new CataloguesPatientFixes(),
            new CataloguesPatientFixes());

    private static final LocalDateTime ADMIS = LocalDateTime.parse("2026-11-02T08:30");
    private static final UUID HULL = UUID.randomUUID();
    private static final UUID GATINEAU = UUID.randomUUID();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID identifiant = UUID.randomUUID();
    private final String installation = UUID.randomUUID().toString();
    private final String patient = UUID.randomUUID().toString();
    private final String urgence = UUID.randomUUID().toString();
    private final SejourRepositoryMemoire sejours = new SejourRepositoryMemoire();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final AdmettreGestionnaire admission = new AdmettreGestionnaire(sejours, () -> identifiant, publies::add);
    private final PasserGestionnaire passage = new PasserGestionnaire(sejours, publies::add);
    private final AnnulerGestionnaire annulation = new AnnulerGestionnaire(sejours);

    @Test
    void doitAdmettreLePatientDansLUniteAuMomentTransmis() {
        // Act
        SejourId id = admission.traiter(new AdmettreCommande(locataire, new AdmissionVue(patient, installation, "V-1",
                urgence, ADMIS, AdmissionVue.Profil.INCONNU)));

        // Assert
        assertThat(id.valeur()).isEqualTo(identifiant);
        assertThat(sejours.tous()).singleElement().satisfies(sejour -> {
            assertThat(sejour.contexte().patient()).isEqualTo(new PatientRef(UUID.fromString(patient)));
            assertThat(sejour.historique().mouvements()).containsExactly(new Mouvement(
                    new UniteRef(UUID.fromString(urgence)), ADMIS, NatureMouvement.ADMISSION));
        });
        assertThat(publies).containsExactly(new MouvementEnregistre(locataire, new MouvementEnregistre.Sujet(
                UUID.fromString(patient), identifiant, UUID.fromString(installation)), "ADMISSION", ADMIS));
    }

    @Test
    void doitFixerLeProfilALAdmissionSansConserverLaNaissance() {
        // Arrange
        AdmissionVue.Profil profil = new AdmissionVue.Profil("CLINIBASE", Optional.of("F"), Optional.of(ADMIS.toLocalDate().minusYears(86)));

        // Act
        admission.traiter(new AdmettreCommande(locataire, new AdmissionVue(patient, installation, "V-1", urgence, ADMIS, profil)));

        // Assert
        assertThat(sejours.tous()).singleElement().extracting(Sejour::profil)
                .isEqualTo(new ProfilAdmission(Optional.of(new CodeSource("CLINIBASE", "F")), Optional.of(86)));
    }

    @Test
    void doitTransfererQuandLePassagePorteUneUnite() {
        // Arrange
        admettre();
        String medecine = UUID.randomUUID().toString();

        // Act
        passage.traiter(new PasserCommande(locataire, new PassageVue(installation, "V-1", Optional.of(medecine),
                ADMIS.plusHours(6))));

        // Assert
        assertThat(seul().historique().mouvements()).last().isEqualTo(new Mouvement(
                new UniteRef(UUID.fromString(medecine)), ADMIS.plusHours(6), NatureMouvement.TRANSFERT));
        assertThat(publies).last().isEqualTo(new MouvementEnregistre(locataire, new MouvementEnregistre.Sujet(
                UUID.fromString(patient), identifiant, UUID.fromString(installation)), "TRANSFERT", ADMIS.plusHours(6)));
    }

    @Test
    void doitFaireSortirQuandLePassageNePortePasDUnite() {
        // Arrange
        admettre();

        // Act
        passage.traiter(new PasserCommande(locataire, new PassageVue(installation, "V-1", Optional.empty(),
                ADMIS.plusDays(2))));

        // Assert
        assertThat(seul().sortie()).contains(ADMIS.plusDays(2));
        assertThat(publies).hasSize(1);
    }

    @Test
    void doitRefuserLePassageDUnSejourInconnu() {
        // Arrange
        PasserCommande commande = new PasserCommande(locataire, new PassageVue(installation, "V-404", Optional.empty(),
                ADMIS));

        // Act & Assert
        assertThatExceptionOfType(SejourIntrouvable.class).isThrownBy(() -> passage.traiter(commande));
    }

    @Test
    void doitAnnulerLeTransfertDuSejour() {
        // Arrange
        admettre();
        passage.traiter(new PasserCommande(locataire, new PassageVue(installation, "V-1",
                Optional.of(UUID.randomUUID().toString()), ADMIS.plusHours(6))));

        // Act
        annulation.traiter(new AnnulerCommande(locataire, new AnnulationVue(installation, "V-1", "TRANSFERT",
                ADMIS.plusHours(7))));

        // Assert
        assertThat(seul().historique().mouvements()).last().extracting(Mouvement::annuleLe)
                .isEqualTo(Optional.of(ADMIS.plusHours(7)));
        assertThat(seul().localisation()).contains(new UniteRef(UUID.fromString(urgence)));
    }

    @Test
    void doitRefuserLAnnulationDUnSejourInconnu() {
        // Arrange
        AnnulerCommande commande = new AnnulerCommande(locataire, new AnnulationVue(installation, "V-404", "SORTIE", ADMIS));

        // Act & Assert
        assertThatExceptionOfType(SejourIntrouvable.class).isThrownBy(() -> annulation.traiter(commande));
    }

    @Test
    void doitListerTousLesSejoursPourUnePorteeSurToutLeTenant() {
        // Arrange
        ListerSejoursGestionnaire liste = new ListerSejoursGestionnaire(lecture(List.of(vue(HULL), vue(GATINEAU))),
                permission -> Optional.empty(), TRADUCTION, patientsConnus(patient));

        // Act
        List<SejourVue> visibles = liste.traiter(new ListerSejoursRequete(locataire, new PatientRef(UUID.fromString(patient))));

        // Assert
        assertThat(visibles).extracting(SejourVue::installationId).containsExactly(HULL, GATINEAU);
    }

    @Test
    void doitNeListerQueLesSejoursDesInstallationsDeLaPortee() {
        // Arrange
        ListerSejoursGestionnaire liste = new ListerSejoursGestionnaire(lecture(List.of(vue(HULL), vue(GATINEAU))),
                permission -> Optional.of(Set.of(GATINEAU)), TRADUCTION, patientsConnus(patient));

        // Act
        List<SejourVue> visibles = liste.traiter(new ListerSejoursRequete(locataire, new PatientRef(UUID.fromString(patient))));

        // Assert
        assertThat(visibles).extracting(SejourVue::installationId).containsExactly(GATINEAU);
    }

    @Test
    void doitRefuserLesSejoursDUnPatientInconnuDuTenant() {
        // Arrange
        ListerSejoursGestionnaire liste = new ListerSejoursGestionnaire(lecture(List.of(vue(HULL))), permission -> Optional.empty(),
                TRADUCTION, patientsConnus(patient));
        ListerSejoursRequete requete = new ListerSejoursRequete(locataire, new PatientRef(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(PatientInconnu.class).isThrownBy(() -> liste.traiter(requete));
    }

    /** Répertoire des patients réduit à l'existence : seuls les patients donnés sont connus du tenant. */
    private static RepertoirePatients patientsConnus(String... connus) {
        return new RepertoirePatients() {
            @Override
            public List<String> rapprocher(LocataireId tenant, String codeType, String valeur) {
                return List.of();
            }

            @Override
            public String inscrire(LocataireId tenant, PatientSourceVue source) {
                throw new UnsupportedOperationException("inscription non sollicitée");
            }

            @Override
            public boolean existe(LocataireId tenant, String patientId) {
                return List.of(connus).contains(patientId);
            }
        };
    }

    /** Lecture fixe des séjours d'un patient ; la liste d'une installation n'est pas sollicitée ici. */
    private static SejourLecture lecture(List<SejourVue> sejours) {
        return new SejourLecture() {
            @Override
            public List<SejourVue> sejoursDe(LocataireId tenant, PatientRef patient) {
                return sejours;
            }

            @Override
            public Page<SejourListeVue> sejours(LocataireId tenant, CriteresSejours criteres) {
                return new Page<>(List.of(), 1, 1, 0);
            }
        };
    }

    private static SejourVue vue(UUID installationId) {
        return new SejourVue(UUID.randomUUID(), installationId, "V-1", ADMIS, new SejourVue.Etat(Optional.empty(),
                Optional.empty()), List.of(), CliniqueVue.VIDE);
    }

    private void admettre() {
        admission.traiter(new AdmettreCommande(locataire, new AdmissionVue(patient, installation, "V-1", urgence, ADMIS, AdmissionVue.Profil.INCONNU)));
    }

    private Sejour seul() {
        return sejours.tous().getFirst();
    }
}
