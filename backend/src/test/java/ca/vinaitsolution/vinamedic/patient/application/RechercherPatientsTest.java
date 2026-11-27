package ca.vinaitsolution.vinamedic.patient.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Tri;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.critere.ChampTriPatient;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresLecturePatients;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresRecherchePatients;
import ca.vinaitsolution.vinamedic.patient.application.port.PatientLecture;
import ca.vinaitsolution.vinamedic.patient.application.requete.ConsulterPatientRequete;
import ca.vinaitsolution.vinamedic.patient.application.requete.RechercherPatientsRequete;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.ConsulterPatientGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire.RechercherPatientsGestionnaire;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientResumeVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.TypeIdentifiantPatientVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.doublure.ChiffrementIdentifiantsFactice;
import ca.vinaitsolution.vinamedic.patient.doublure.TypesIdentifiantPatientMemoire;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class RechercherPatientsTest {

    private static final TypeIdentifiantRef NAS = new TypeIdentifiantRef(UUID.randomUUID());
    private static final CriteresRecherchePatients.Page PAGE = new CriteresRecherchePatients.Page(
            new Pagination(1, 20), new Tri<>(ChampTriPatient.NOM, false));
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LectureEspion lecture = new LectureEspion();
    private final ChiffrementIdentifiantsFactice chiffrement = new ChiffrementIdentifiantsFactice();
    private final RechercherPatientsGestionnaire recherche = new RechercherPatientsGestionnaire(lecture,
            new TypesIdentifiantPatientMemoire().avec("NAS", new TypeIdentifiantPatientVue(NAS, false, 3, true, true),
                    valeur -> !valeur.endsWith("7")), chiffrement);

    @Test
    void doitRechercherParPrefixeDeNomNormalise() {
        // Arrange
        CriteresRecherchePatients criteres = new CriteresRecherchePatients(Optional.of("bél"), Optional.empty(),
                Optional.empty(), PAGE);

        // Act
        recherche.traiter(new RechercherPatientsRequete(locataire, criteres));

        // Assert
        assertThat(lecture.recus).singleElement().extracting(CriteresLecturePatients::prefixeNomNormalise)
                .isEqualTo(Optional.of("BEL"));
    }

    @Test
    void doitRechercherUnIdentifiantParSonEmpreinteSeulement() {
        // Arrange
        CriteresRecherchePatients criteres = new CriteresRecherchePatients(Optional.empty(), Optional.empty(),
                Optional.of(new CriteresRecherchePatients.Identifiant("NAS", "046 454 286")), PAGE);

        // Act
        recherche.traiter(new RechercherPatientsRequete(locataire, criteres));

        // Assert
        assertThat(lecture.recus).singleElement().extracting(CriteresLecturePatients::identifiant)
                .isEqualTo(Optional.of(new CriteresLecturePatients.Empreintes(NAS,
                        chiffrement.empreinte(locataire, NAS, "046454286"))));
    }

    @Test
    void doitRepondrePageVideSansInterrogerPourUneValeurInvalide() {
        // Arrange
        CriteresRecherchePatients criteres = new CriteresRecherchePatients(Optional.empty(), Optional.empty(),
                Optional.of(new CriteresRecherchePatients.Identifiant("NAS", "046454287")), PAGE);

        // Act
        Page<PatientResumeVue> page = recherche.traiter(new RechercherPatientsRequete(locataire, criteres));

        // Assert
        assertThat(page.total()).isZero();
        assertThat(lecture.recus).isEmpty();
    }

    @Test
    void doitExigerDeuxCaracteresDeNom() {
        // Arrange
        CriteresRecherchePatients criteres = new CriteresRecherchePatients(Optional.of("é"), Optional.empty(),
                Optional.empty(), PAGE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> recherche.traiter(
                new RechercherPatientsRequete(locataire, criteres)));
    }

    @Test
    void doitConsulterLaFicheParLaProjection() {
        // Arrange
        ConsulterPatientGestionnaire consultation = new ConsulterPatientGestionnaire(lecture);

        // Act
        Optional<PatientVue> fiche = consultation.traiter(new ConsulterPatientRequete(locataire,
                new PatientId(UUID.randomUUID())));

        // Assert
        assertThat(fiche).isEmpty();
    }

    /** Espion de la projection : retient les critères résolus. */
    private static final class LectureEspion implements PatientLecture {

        private final List<CriteresLecturePatients> recus = new ArrayList<>();

        @Override
        public Optional<PatientVue> consulter(LocataireId locataire, PatientId patient) {
            return Optional.empty();
        }

        @Override
        public Page<PatientResumeVue> rechercher(LocataireId locataire, CriteresLecturePatients criteres) {
            recus.add(criteres);
            return new Page<>(List.of(), 1, 20, 0);
        }
    }
}
