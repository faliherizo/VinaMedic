package ca.vinaitsolution.vinamedic.laboratoire.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrectionAttendue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.PatientDifferent;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ResultatIntrouvable;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.VersionsEpuisees;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Cycle des statuts et des versions d'un résultat (ST-01 bis, règle 6 ; CA-1, CA-2, CA-4). */
class ResultatDomaineTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final Resultat.Rattachement rattachement = new Resultat.Rattachement(patient,
            new OrigineResultat("SIL-P", "L-1"));

    @ParameterizedTest
    @EnumSource(value = StatutResultat.class, names = {"PRELIMINAIRE", "FINAL"})
    void doitRecevoirUnPremierResultatPreliminaireOuFinal(StatutResultat statut) {
        // Act
        Resultat resultat = Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire, rattachement,
                LaboratoireFabrique.version(statut));

        // Assert
        assertThat(resultat.versions()).singleElement().extracting(VersionResultat::statut).isEqualTo(statut);
        assertThat(resultat.courante().statut()).isEqualTo(statut);
        assertThat(resultat.rattachement()).isEqualTo(rattachement);
        assertThat(resultat.locataire()).isEqualTo(locataire);
    }

    @Test
    void doitRefuserLaCorrectionDUnResultatInconnu() {
        // Arrange
        VersionResultat correction = LaboratoireFabrique.version(StatutResultat.CORRIGE);
        ResultatId id = new ResultatId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ResultatIntrouvable.class)
                .isThrownBy(() -> Resultat.recevoir(id, locataire, rattachement, correction))
                .extracting(ResultatIntrouvable::code).isEqualTo("laboratoire.resultat.introuvable");
    }

    @ParameterizedTest(name = "{0} puis {1}")
    @CsvSource({"PRELIMINAIRE, PRELIMINAIRE", "PRELIMINAIRE, FINAL", "PRELIMINAIRE, CORRIGE", "FINAL, CORRIGE",
            "CORRIGE, CORRIGE"})
    void doitAjouterUneVersionAdmise(StatutResultat premier, StatutResultat suivant) {
        // Arrange
        Resultat resultat = new Resultat(new ResultatId(UUID.randomUUID()), locataire, rattachement,
                List.of(LaboratoireFabrique.version(premier)));

        // Act
        resultat.reviser(patient, LaboratoireFabrique.version(suivant));

        // Assert
        assertThat(resultat.versions()).extracting(VersionResultat::statut).containsExactly(premier, suivant);
    }

    @ParameterizedTest(name = "{0} puis {1}")
    @CsvSource({"FINAL, PRELIMINAIRE", "FINAL, FINAL", "CORRIGE, FINAL", "CORRIGE, PRELIMINAIRE"})
    void doitExigerUneCorrectionApresUnResultatDefinitif(StatutResultat definitif, StatutResultat suivant) {
        // Arrange
        Resultat resultat = new Resultat(new ResultatId(UUID.randomUUID()), locataire, rattachement,
                List.of(LaboratoireFabrique.version(definitif)));
        VersionResultat version = LaboratoireFabrique.version(suivant);

        // Act & Assert
        assertThatExceptionOfType(CorrectionAttendue.class).isThrownBy(() -> resultat.reviser(patient, version));
    }

    @Test
    void doitRefuserUnAutrePatient() {
        // Arrange
        Resultat resultat = LaboratoireFabrique.resultat(locataire, patient, "L-2");
        PatientRef autre = new PatientRef(UUID.randomUUID());
        VersionResultat version = LaboratoireFabrique.version(StatutResultat.FINAL);

        // Act & Assert
        assertThatExceptionOfType(PatientDifferent.class).isThrownBy(() -> resultat.reviser(autre, version));
    }

    @Test
    void doitBornerLeNombreDeVersions() {
        // Arrange
        Resultat resultat = new Resultat(new ResultatId(UUID.randomUUID()), locataire, rattachement,
                Collections.nCopies(Resultat.VERSIONS_MAXIMALES, LaboratoireFabrique.version(StatutResultat.PRELIMINAIRE)));
        VersionResultat version = LaboratoireFabrique.version(StatutResultat.FINAL);

        // Act & Assert
        assertThatExceptionOfType(VersionsEpuisees.class).isThrownBy(() -> resultat.reviser(patient, version));
    }

    @Test
    void doitAccepterLaDerniereVersionAdmise() {
        // Arrange
        Resultat resultat = new Resultat(new ResultatId(UUID.randomUUID()), locataire, rattachement,
                Collections.nCopies(Resultat.VERSIONS_MAXIMALES - 1,
                        LaboratoireFabrique.version(StatutResultat.PRELIMINAIRE)));

        // Act
        resultat.reviser(patient, LaboratoireFabrique.version(StatutResultat.FINAL));

        // Assert
        assertThat(resultat.versions()).hasSize(Resultat.VERSIONS_MAXIMALES);
    }

    @Test
    void doitExigerAuMoinsUneVersion() {
        // Arrange
        ResultatId id = new ResultatId(UUID.randomUUID());
        List<VersionResultat> aucune = List.of();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Resultat(id, locataire, rattachement, aucune));
    }

    @Test
    void doitProtegerSesVersionsDesModificationsExterieures() {
        // Arrange
        Resultat resultat = LaboratoireFabrique.resultat(locataire, patient, "L-3");
        List<VersionResultat> versions = resultat.versions();

        // Act & Assert
        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> versions.add(LaboratoireFabrique.version(StatutResultat.FINAL)));
    }
}
