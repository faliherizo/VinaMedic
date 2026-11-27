package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Tri;
import ca.vinaitsolution.vinamedic.patient.application.critere.ChampTriPatient;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresLecturePatients;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresRecherchePatients;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql.PatientLectureSql;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PatientLectureAdaptateurTriTest {

    @Test
    void doitTraduireLeTriParNomEnColonnesStables() {
        // Act
        String ordre = PatientLectureAdaptateur.ordre(new Tri<>(ChampTriPatient.NOM, true));

        // Assert
        assertThat(ordre).isEqualTo("p.nom_normalise USING ~>~, p.prenom DESC, p.id DESC");
    }

    @Test
    void doitTraduireLeTriParNaissance() {
        // Act
        String ordre = PatientLectureAdaptateur.ordre(new Tri<>(ChampTriPatient.DATE_NAISSANCE, false));

        // Assert
        assertThat(ordre).isEqualTo("p.date_naissance ASC, p.id ASC");
    }

    @Test
    void doitBornerLePrefixeParSonSuccesseurImmediat() {
        // Act
        String borne = PatientLectureAdaptateur.borneSuperieure("TRE");

        // Assert
        assertThat(borne).isEqualTo("TRF");
    }

    @Test
    void doitNAssemblerQueLesFiltresDesCriteresPresents() {
        // Arrange
        CriteresLecturePatients criteres = new CriteresLecturePatients(Optional.of("TRE"), Optional.empty(),
                Optional.empty(), new CriteresRecherchePatients.Page(new Pagination(1, 20),
                new Tri<>(ChampTriPatient.NOM, false)));

        // Act
        String filtres = PatientLectureAdaptateur.filtres(criteres);

        // Assert
        assertThat(filtres).contains(PatientLectureSql.FILTRE_NOM).doesNotContain(PatientLectureSql.FILTRE_NAISSANCE,
                PatientLectureSql.FILTRE_IDENTIFIANT);
    }
}
