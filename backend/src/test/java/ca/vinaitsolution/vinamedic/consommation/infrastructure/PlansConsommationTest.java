package ca.vinaitsolution.vinamedic.consommation.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql.PresencesUnitesSql;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.AdministrationsPopulationSql;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.CatalogueDddSql;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plans d'exécution des lectures de la consommation (VM-07 §8), relevés sous le rôle applicatif dans la portée d'un tenant (RLS
 * en filtre). Le parcours séquentiel est écarté pour la transaction ({@code enable_seqscan = off}) : sur le petit jeu de l'essai,
 * le planificateur le préférerait ; l'essai établit que l'index nommé sert la requête, comme sur le volume de mesure.
 */
@Transactional
class PlansConsommationTest extends IntegrationPostgres {

    private static final LocalDate DU = LocalDate.of(2026, 10, 1);
    private static final LocalDate AU = LocalDate.of(2026, 10, 31);

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private PorteeLocataire portee;

    @BeforeEach
    void ecarterLeParcoursSequentiel() {
        portee.appliquer(new LocataireId(UUID.randomUUID()));
        jdbc.sql("SET LOCAL enable_seqscan = off").update();
    }

    @Test
    void doitLireLesAdministrationsDeLaPeriodeParLIndexDesJours() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        amorcerUneAnneeDAdministrations(locataire);
        portee.appliquer(new LocataireId(locataire));

        // Act
        String plan = plan(jdbc.sql("EXPLAIN " + AdministrationsPopulationSql.POPULATION).param("locataire", locataire)
                .param("du", DU).param("au", AU).param("limite", 200_001));

        // Assert
        assertThat(plan).contains("administration_jour_ix").contains("administration_cloture_uk");
    }

    @Test
    void doitLireLesSejoursDeLaPeriodeParLIndexDePeriode() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        amorcerTroisAnsDeSejours(locataire);
        portee.appliquer(new LocataireId(locataire));

        // Act
        String plan = plan(jdbc.sql("EXPLAIN " + PresencesUnitesSql.PRESENCES).param("locataire", locataire)
                .param("toutes", true).param("unites", "").param("debut", DU.atStartOfDay())
                .param("fin", AU.plusDays(1).atStartOfDay()).param("limite", 200_001));

        // Assert
        assertThat(plan).contains("WindowAgg").contains("sejour_periode_ix").contains("mouvement_pk");
    }

    @Test
    void doitLireLesDddDuTenantParLaCleDuReferentiel() {
        // Arrange
        UUID locataire = UUID.randomUUID();

        // Act
        String plan = plan(jdbc.sql("EXPLAIN " + CatalogueDddSql.DDD).param("locataire", locataire));

        // Assert
        assertThat(plan).contains("ddd_reference_pk");
    }

    /**
     * Une année de doses (10 par jour) dans le tenant, statistiques recalculées : sur un tenant vide, la clé primaire et l'index
     * des jours ont le même coût estimé et le planificateur prend la première ; avec un volume réaliste, un mois n'en lit qu'un
     * douzième et l'index des jours l'emporte, comme sur le jeu de mesure. Amorçage par le propriétaire (hors RLS).
     */
    private static void amorcerUneAnneeDAdministrations(UUID locataire) {
        JdbcClient proprietaire = proprietaire();
        UUID antimicrobien = UUID.randomUUID();
        proprietaire.sql("INSERT INTO pharmacie.antimicrobien (locataire_id, id, code, libelle_fr, abreviation, code_atc) "
                + "VALUES (:locataire, :id, 'PLAN', 'Plan', 'PLAN', 'J01XX01')").param("locataire", locataire)
                .param("id", antimicrobien).update();
        proprietaire.sql("INSERT INTO pharmacie.administration (locataire_id, id, patient_id, connecteur, systeme_source, "
                + "identifiant_source, controle, action, antimicrobien_id, antimicrobien_code, quantite, unite, voie, administree_le, "
                + "jour, recue_le) SELECT :locataire, gen_random_uuid(), gen_random_uuid(), 'GX-PLAN', 'GESPHARX', 'PLAN-' || n, "
                + "'PLAN-' || n, 'AJOUT', :antimicrobien, 'PLAN', 1, 'G', 'IV', TIMESTAMP '2026-01-01 08:00' + (n / 10) * INTERVAL '1 day', "
                + "(TIMESTAMP '2026-01-01 08:00' + (n / 10) * INTERVAL '1 day')::date, now() FROM generate_series(0, 3649) AS n")
                .param("locataire", locataire).param("antimicrobien", antimicrobien).update();
        proprietaire.sql("ANALYZE pharmacie.administration").update();
    }

    /**
     * Trois ans de séjours d'une semaine (10 admissions par jour), chacun avec son admission et sa sortie, statistiques
     * recalculées : un mois n'en touche qu'un trente-sixième, l'index de période l'emporte sur la clé primaire.
     */
    private static void amorcerTroisAnsDeSejours(UUID locataire) {
        JdbcClient proprietaire = proprietaire();
        proprietaire.sql("INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, "
                + "sorti_le) SELECT :locataire, md5(:texte || n)::uuid, gen_random_uuid(), gen_random_uuid(), 'PLAN-' || n, "
                + "TIMESTAMP '2024-01-01 08:00' + (n / 10) * INTERVAL '1 day', "
                + "TIMESTAMP '2024-01-08 08:00' + (n / 10) * INTERVAL '1 day' FROM generate_series(0, 10949) AS n")
                .param("locataire", locataire).param("texte", locataire.toString()).update();
        proprietaire.sql("INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature) "
                + "SELECT locataire_id, id, 1, installation_id, admis_le, 'ADMISSION' FROM parcours.sejour "
                + "WHERE locataire_id = :locataire UNION ALL SELECT locataire_id, id, 2, installation_id, sorti_le, 'SORTIE' "
                + "FROM parcours.sejour WHERE locataire_id = :locataire").param("locataire", locataire).update();
        proprietaire.sql("ANALYZE parcours.sejour").update();
        proprietaire.sql("ANALYZE parcours.mouvement").update();
    }

    private static String plan(JdbcClient.StatementSpec explain) {
        List<String> lignes = explain.query(String.class).list();
        return String.join("\n", lignes);
    }
}
