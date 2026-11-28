package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HistoriqueIncoherent;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Administrations en ajout seul, vérifiées dans le catalogue PostgreSQL (ADR 0042) : le rôle applicatif lit et insère, rien
 * d'autre ; hors portée plateforme, même le propriétaire ne modifie, ne supprime ni ne tronque une administration reçue ; une
 * ligne ne clôt qu'une administration, une seule fois, et le jour suit l'instant administré.
 */
class HistoriqueAdministrationsAjoutSeulTest extends IntegrationPostgres {

    private static final String PRIVILEGE = "SELECT has_table_privilege(:role, 'pharmacie.administration', :privilege)";

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    @Autowired
    private AdministrationRepository administrations;

    private Administration enregistree() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(locataire, "PIP-TAZO");
        antimicrobiens.ajouter(antimicrobien);
        Administration administration = AdministrationFabrique.ajout(AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()),
                antimicrobien, AdministrationFabrique.MATIN), locataire, "EXE-" + UUID.randomUUID());
        administrations.ajouter(administration);
        return administration;
    }

    @ParameterizedTest(name = "{0} : {1}")
    @CsvSource({"SELECT,true", "INSERT,true", "UPDATE,false", "DELETE,false", "TRUNCATE,false"})
    void doitLimiterLeRoleApplicatifALaLectureEtALAjout(String privilege, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(PRIVILEGE).param("role", ROLE_APPLICATION).param("privilege", privilege)
                .query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "suppression|DELETE FROM pharmacie.administration WHERE id = :id",
            "modification de la quantité|UPDATE pharmacie.administration SET quantite = 99 WHERE id = :id",
            "changement d'usager|UPDATE pharmacie.administration SET patient_id = gen_random_uuid() WHERE id = :id"})
    void doitRefuserAuProprietaireToutEffacementOuReecriture(String cas, String reecriture) {
        // Arrange
        Administration administration = enregistree();

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(reecriture)
                .param("id", administration.id().valeur()).update()).havingRootCause()
                .withMessageContaining("administrations en ajout seul");
    }

    @Test
    void doitRefuserAuProprietaireDeTronquerLesAdministrations() {
        // Arrange
        String troncature = "TRUNCATE pharmacie.administration";

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(troncature).update())
                .havingRootCause().withMessageContaining("TRUNCATE refusé");
    }

    @Test
    void doitSignalerUnHistoriqueIncoherentPlutotQuEchouer() {
        // Arrange
        Administration premiere = enregistree();
        Administration autre = AdministrationFabrique.ajout(premiere.faits(), premiere.locataire(), "EXE-AUTRE");
        administrations.ajouter(autre);
        proprietaire().sql("INSERT INTO pharmacie.administration SELECT a.locataire_id, gen_random_uuid(), a.patient_id, a.sejour_id, "
                + "a.connecteur, a.systeme_source, a.identifiant_source, 'MSG-CORROMPU', 'REMPLACEMENT', b.id, a.antimicrobien_id, "
                + "a.antimicrobien_code, a.quantite, a.unite, a.voie, a.administree_le, a.jour, a.frequence, a.ordonnance_source, "
                + "a.recue_le FROM pharmacie.administration a JOIN pharmacie.administration b ON b.id = :autre WHERE a.id = :id")
                .param("id", premiere.id().valeur()).param("autre", autre.id().valeur()).update();

        // Act & Assert
        assertThatExceptionOfType(HistoriqueIncoherent.class).isThrownBy(() -> administrations.enVigueur(premiere.locataire(),
                premiere.origine().cle()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = ';', quoteCharacter = '"', value = {
            "ajout qui clôt;administration_cloture_ck;INSERT INTO pharmacie.administration SELECT locataire_id, gen_random_uuid(), "
                    + "patient_id, sejour_id, connecteur, systeme_source, identifiant_source, controle, 'AJOUT', id, antimicrobien_id, "
                    + "antimicrobien_code, quantite, unite, voie, administree_le, jour, frequence, ordonnance_source, recue_le "
                    + "FROM pharmacie.administration WHERE id = :id",
            "jour différent de l'instant;administration_jour_ck;INSERT INTO pharmacie.administration SELECT locataire_id, "
                    + "gen_random_uuid(), patient_id, sejour_id, connecteur, systeme_source, concat(identifiant_source, '-J'), controle, 'AJOUT', NULL, "
                    + "antimicrobien_id, antimicrobien_code, quantite, unite, voie, administree_le, jour + 1, frequence, "
                    + "ordonnance_source, recue_le FROM pharmacie.administration WHERE id = :id",
            "quantité nulle;administration_quantite_ck;INSERT INTO pharmacie.administration SELECT locataire_id, gen_random_uuid(), "
                    + "patient_id, sejour_id, connecteur, systeme_source, concat(identifiant_source, '-Q'), controle, 'AJOUT', NULL, antimicrobien_id, "
                    + "antimicrobien_code, 0, unite, voie, administree_le, jour, frequence, ordonnance_source, recue_le "
                    + "FROM pharmacie.administration WHERE id = :id"})
    void doitRefuserUneLigneIncoherenteMemeAuProprietaire(String cas, String contrainte, String insertion) {
        // Arrange
        Administration administration = enregistree();

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(insertion)
                .param("id", administration.id().valeur()).update()).havingRootCause().withMessageContaining(contrainte);
    }
}
