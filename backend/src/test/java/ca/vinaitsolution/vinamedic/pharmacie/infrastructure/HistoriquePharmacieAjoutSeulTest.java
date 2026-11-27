package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Historique en ajout seul, vérifié dans le catalogue PostgreSQL (ADR 0041) : le rôle applicatif ne supprime ni ne modifie une
 * DDD ni une période (hormis la fin d'une période), et même le propriétaire en est empêché par le déclencheur.
 */
class HistoriquePharmacieAjoutSeulTest extends IntegrationPostgres {

    private static final String PRIVILEGE = "SELECT has_table_privilege(:role, :table, :privilege)";

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    @ParameterizedTest(name = "{0} {1} : {2}")
    @CsvSource({"pharmacie.ddd_reference,DELETE,false", "pharmacie.ddd_reference,UPDATE,false",
            "pharmacie.ddd_reference,INSERT,true", "pharmacie.periode_surveillance,DELETE,false",
            "pharmacie.periode_surveillance,INSERT,true", "pharmacie.antimicrobien,DELETE,false",
            "pharmacie.parametres,DELETE,false"})
    void doitLimiterLeRoleApplicatifALAjoutSurLHistorique(String table, String privilege, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(PRIVILEGE).param("role", ROLE_APPLICATION).param("table", table)
                .param("privilege", privilege).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @Test
    void doitNAccorderAuRoleApplicatifQueLaFinDUnePeriodeEnMiseAJour() {
        // Act
        Map<String, Object> colonnes = proprietaire().sql("SELECT has_column_privilege(:role, 'pharmacie.periode_surveillance', "
                + "'fin', 'UPDATE') AS fin, has_column_privilege(:role, 'pharmacie.periode_surveillance', 'debut', 'UPDATE') "
                + "AS debut").param("role", ROLE_APPLICATION).query().singleRow();

        // Assert
        assertThat(colonnes).containsEntry("fin", true).containsEntry("debut", false);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "suppression d'une DDD|DELETE FROM pharmacie.ddd_reference WHERE antimicrobien_id = :id",
            "modification d'une DDD|UPDATE pharmacie.ddd_reference SET quantite = 99 WHERE antimicrobien_id = :id",
            "suppression d'une période|DELETE FROM pharmacie.periode_surveillance WHERE antimicrobien_id = :id",
            "réouverture d'une période close|UPDATE pharmacie.periode_surveillance SET fin = NULL WHERE antimicrobien_id = :id "
                    + "AND fin IS NOT NULL",
            "déplacement d'un début|UPDATE pharmacie.periode_surveillance SET debut = debut - 1 WHERE antimicrobien_id = :id"})
    void doitRefuserAuProprietaireToutEffacementOuReecritureDeLHistorique(String cas, String reecriture) {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "HIST");
        antimicrobiens.ajouter(antimicrobien);

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(reecriture)
                .param("id", antimicrobien.id().valeur()).update()).havingRootCause().withMessageContaining("historique en ajout seul");
    }
}
