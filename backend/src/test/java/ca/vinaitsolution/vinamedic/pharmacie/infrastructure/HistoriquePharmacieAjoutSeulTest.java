package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Historique en ajout seul, vérifié dans le catalogue PostgreSQL (ADR 0041) : le rôle applicatif ne supprime ni ne modifie une
 * DDD ni une période (hormis la fin d'une période), ni le code d'un antimicrobien ; hors portée plateforme, même le propriétaire
 * ne peut ni effacer, ni tronquer, ni réécrire l'historique, ni y saisir une date antérieure à aujourd'hui ; aucune période ne
 * chevauche une autre.
 */
class HistoriquePharmacieAjoutSeulTest extends IntegrationPostgres {

    private static final String PRIVILEGE = "SELECT has_table_privilege(:role, :table, :privilege)";

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    @ParameterizedTest(name = "{0} {1} : {2}")
    @CsvSource({"pharmacie.ddd_reference,DELETE,false", "pharmacie.ddd_reference,UPDATE,false",
            "pharmacie.ddd_reference,INSERT,true", "pharmacie.periode_surveillance,DELETE,false",
            "pharmacie.periode_surveillance,INSERT,true", "pharmacie.antimicrobien,DELETE,false",
            "pharmacie.antimicrobien,UPDATE,false", "pharmacie.ddd_reference,TRUNCATE,false",
            "pharmacie.periode_surveillance,TRUNCATE,false",
            "pharmacie.parametres,DELETE,false"})
    void doitLimiterLeRoleApplicatifALAjoutSurLHistorique(String table, String privilege, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(PRIVILEGE).param("role", ROLE_APPLICATION).param("table", table)
                .param("privilege", privilege).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "UPDATE de pharmacie.antimicrobien.{0} : {1}")
    @CsvSource({"code,false", "locataire_id,false", "id,false", "libelle_fr,true", "abreviation,true", "code_atc,true",
            "version,true", "modifie_par,true"})
    void doitLimiterLaMiseAJourDUnAntimicrobienAuxColonnesModifiables(String colonne, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql("SELECT has_column_privilege(:role, 'pharmacie.antimicrobien', :colonne, 'UPDATE')")
                .param("role", ROLE_APPLICATION).param("colonne", colonne).query(Boolean.class).single();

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

    // Avant-hier plutôt qu'hier : current_date suit le fuseau de la session (UTC), le déclencheur celui de la plateforme.
    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "suppression d'une DDD|DELETE FROM pharmacie.ddd_reference WHERE antimicrobien_id = :id",
            "modification d'une DDD|UPDATE pharmacie.ddd_reference SET quantite = 99 WHERE antimicrobien_id = :id",
            "suppression d'une période|DELETE FROM pharmacie.periode_surveillance WHERE antimicrobien_id = :id",
            "réouverture d'une période close|UPDATE pharmacie.periode_surveillance SET fin = NULL WHERE antimicrobien_id = :id "
                    + "AND fin IS NOT NULL",
            "déplacement d'un début|UPDATE pharmacie.periode_surveillance SET debut = debut - 1 WHERE antimicrobien_id = :id",
            "DDD datée d'avant-hier|INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, voie, effet_du, quantite, unite) "
                    + "SELECT locataire_id, id, 'SC', current_date - 2, 1, 'G' FROM pharmacie.antimicrobien WHERE id = :id",
            "période commencée avant-hier|INSERT INTO pharmacie.periode_surveillance (locataire_id, antimicrobien_id, debut, fin) "
                    + "SELECT locataire_id, id, current_date - 2, current_date + 1 FROM pharmacie.antimicrobien WHERE id = :id",
            "retrait daté d'avant-hier|UPDATE pharmacie.periode_surveillance SET fin = current_date - 2 WHERE antimicrobien_id = :id "
                    + "AND fin IS NULL"})
    void doitRefuserAuProprietaireToutEffacementOuReecritureDeLHistorique(String cas, String reecriture) {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "HIST");
        antimicrobiens.ajouter(antimicrobien);

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(reecriture)
                .param("id", antimicrobien.id().valeur()).update()).havingRootCause().withMessageContaining("historique en ajout seul");
    }

    @ParameterizedTest(name = "TRUNCATE {0}")
    @ValueSource(strings = {"pharmacie.ddd_reference", "pharmacie.periode_surveillance"})
    void doitRefuserAuProprietaireDeTronquerLHistorique(String table) {
        // Arrange
        String troncature = "TRUNCATE " + table;

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(troncature).update())
                .havingRootCause().withMessageContaining("TRUNCATE refusé");
    }

    @Test
    void doitAdmettreEnPorteePlateformeUneSaisieAnterieureAAujourdhui() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "AMORCE");
        antimicrobiens.ajouter(antimicrobien);

        // Act
        int inserees = enPorteePlateforme(base -> base.sql("INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, "
                + "voie, effet_du, quantite, unite) VALUES (:locataire, :id, 'IV', DATE '2019-01-01', 14, 'G')")
                .param("locataire", antimicrobien.locataire().valeur()).param("id", antimicrobien.id().valeur()).update());

        // Assert
        assertThat(inserees).isEqualTo(1);
    }

    @Test
    void doitRefuserDeuxPeriodesQuiSeChevauchentMemeEnPorteePlateforme() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "CHEVAUCHE");
        antimicrobiens.ajouter(antimicrobien);
        String periode = "INSERT INTO pharmacie.periode_surveillance (locataire_id, antimicrobien_id, debut, fin) "
                + "VALUES (:locataire, :id, CAST(:debut AS DATE), CAST(:fin AS DATE))";

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> enPorteePlateforme(base -> {
            base.sql(periode).param("locataire", antimicrobien.locataire().valeur()).param("id", antimicrobien.id().valeur())
                    .param("debut", "2020-01-01").param("fin", "2022-01-01").update();
            return base.sql(periode).param("locataire", antimicrobien.locataire().valeur()).param("id", antimicrobien.id().valeur())
                    .param("debut", "2021-01-01").param("fin", "2023-01-01").update();
        })).havingRootCause().withMessageContaining("periode_surveillance_sans_chevauchement");
    }

    /** Une seule connexion du propriétaire, en portée « plateforme » (amorçage, destruction d'un tenant). */
    private static int enPorteePlateforme(Function<JdbcClient, Integer> ecriture) {
        SingleConnectionDataSource connexion = new SingleConnectionDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword(), true);
        try {
            JdbcClient base = JdbcClient.create(connexion);
            base.sql("SELECT set_config('app.portee', 'plateforme', false)").query(String.class).single();
            return ecriture.apply(base);
        } finally {
            connexion.destroy();
        }
    }
}
