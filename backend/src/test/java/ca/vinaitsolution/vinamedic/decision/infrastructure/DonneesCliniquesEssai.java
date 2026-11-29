package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Données cliniques d'essai écrites par le propriétaire, en portée plateforme (historiques passés en ajout seul) : antimicrobien
 * et période de surveillance (VM-01), administrations quotidiennes (VM-04), échelle de priorité désignée (referentiel).
 */
public final class DonneesCliniquesEssai {

    public static final LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));

    private final UUID locataire;

    public DonneesCliniquesEssai(UUID locataire) {
        this.locataire = locataire;
    }

    private static void enPorteePlateforme(Consumer<JdbcClient> ecriture) {
        SingleConnectionDataSource source = new SingleConnectionDataSource(IntegrationPostgres.POSTGRES.getJdbcUrl(),
                IntegrationPostgres.POSTGRES.getUsername(), IntegrationPostgres.POSTGRES.getPassword(), true);
        try {
            JdbcClient jdbc = JdbcClient.create(source);
            new TransactionTemplate(new DataSourceTransactionManager(source)).executeWithoutResult(etat -> {
                jdbc.sql("SELECT set_config('app.portee', 'plateforme', true)").query().singleRow();
                ecriture.accept(jdbc);
            });
        } finally {
            source.destroy();
        }
    }

    /** Antimicrobien enregistré : identifiant et code. */
    public record Molecule(UUID id, String code) {
    }

    /** Antimicrobien sous surveillance du jour {@code debut} (inclus) au jour {@code fin} (exclu, ou en cours si nul). */
    public Molecule antimicrobien(String code, String codeAtc, LocalDate debut, LocalDate fin) {
        UUID id = UUID.randomUUID();
        enPorteePlateforme(jdbc -> {
            jdbc.sql("INSERT INTO pharmacie.antimicrobien (locataire_id, id, code, libelle_fr, abreviation, code_atc) "
                    + "VALUES (:t, :id, :code, :code, :code, :atc)").param("t", locataire).param("id", id).param("code", code)
                    .param("atc", codeAtc).update();
            jdbc.sql("INSERT INTO pharmacie.periode_surveillance (locataire_id, antimicrobien_id, debut, fin) "
                    + "VALUES (:t, :id, :debut, :fin)").param("t", locataire).param("id", id).param("debut", debut)
                    .param("fin", fin, java.sql.Types.DATE).update();
        });
        return new Molecule(id, code);
    }

    /** Une administration quotidienne de l'antimicrobien, du jour {@code du} au jour {@code au} inclus. */
    public void administrations(UUID patient, Molecule molecule, LocalDate du, LocalDate au) {
        enPorteePlateforme(jdbc -> du.datesUntil(au.plusDays(1)).forEach(jour -> jdbc.sql("INSERT INTO pharmacie.administration "
                        + "(locataire_id, id, patient_id, connecteur, systeme_source, identifiant_source, controle, action, "
                        + "antimicrobien_id, antimicrobien_code, quantite, unite, voie, administree_le, jour, recue_le) VALUES "
                        + "(:t, gen_random_uuid(), :patient, 'ESSAI', 'ESSAI', :source, 'C', 'AJOUT', :atb, :code, 1, 'G', 'IV', "
                        + ":instant, :jour, now())").param("t", locataire).param("patient", patient)
                .param("source", UUID.randomUUID().toString()).param("atb", molecule.id()).param("code", molecule.code())
                .param("instant", jour.atTime(8, 0)).param("jour", jour).update()));
    }

    /** Échelle de priorité désignée (rôle decision.priorites) : URGENTE (ordre 1) puis FAIBLE (ordre 2). */
    public void echelle() {
        UUID catalogue = UUID.randomUUID();
        enPorteePlateforme(jdbc -> {
            jdbc.sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :c, 'priorites', "
                    + "'{\"fr-CA\": \"Priorités\"}'::jsonb)").param("t", locataire).param("c", catalogue).update();
            jdbc.sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                    + "VALUES (:t, gen_random_uuid(), :c, 'URGENTE', '{\"fr-CA\": \"Urgente\", \"en-CA\": \"Urgent\"}'::jsonb, 1, "
                    + "DATE '2020-01-01'), (:t, gen_random_uuid(), :c, 'FAIBLE', '{\"fr-CA\": \"Faible\"}'::jsonb, 2, "
                    + "DATE '2020-01-01')").param("t", locataire).param("c", catalogue).update();
            jdbc.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) "
                    + "VALUES (:t, 'decision.priorites', :c)").param("t", locataire).param("c", catalogue).update();
        });
    }

    /** Une administration de l'antimicrobien à l'heure locale donnée (VM-11 : moment et durée de l'antibioprophylaxie). */
    public void administration(UUID patient, Molecule molecule, LocalDateTime le) {
        enPorteePlateforme(jdbc -> jdbc.sql("INSERT INTO pharmacie.administration "
                        + "(locataire_id, id, patient_id, connecteur, systeme_source, identifiant_source, controle, action, "
                        + "antimicrobien_id, antimicrobien_code, quantite, unite, voie, administree_le, jour, recue_le) VALUES "
                        + "(:t, gen_random_uuid(), :patient, 'ESSAI', 'ESSAI', :source, 'C', 'AJOUT', :atb, :code, 1, 'G', 'IV', "
                        + ":instant, :jour, now())").param("t", locataire).param("patient", patient)
                .param("source", UUID.randomUUID().toString()).param("atb", molecule.id()).param("code", molecule.code())
                .param("instant", le).param("jour", le.toLocalDate()).update());
    }

    /** Usager du tenant (VM-11 : la saisie d'un cas chirurgical exige un usager existant). */
    public UUID patient() {
        UUID id = UUID.randomUUID();
        enPorteePlateforme(jdbc -> jdbc.sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, "
                + "date_naissance, etat_identite) VALUES (:t, :id, 'Essai', 'Usager', 'ESSAI', DATE '1950-01-01', 'PROVISOIRE')")
                .param("t", locataire).param("id", id).update());
        return id;
    }

    /** Types de chirurgie désignés (rôle decision.types-chirurgie), dans l'ordre donné ; libellé fr-CA = code. */
    public void typesChirurgie(String... codes) {
        UUID catalogue = UUID.randomUUID();
        enPorteePlateforme(jdbc -> {
            jdbc.sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :c, 'types-chirurgie', "
                    + "'{\"fr-CA\": \"Types de chirurgie\"}'::jsonb)").param("t", locataire).param("c", catalogue).update();
            for (int rang = 0; rang < codes.length; rang++) {
                jdbc.sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                        + "VALUES (:t, gen_random_uuid(), :c, :code, jsonb_build_object('fr-CA', CAST(:code AS text)), :ordre, "
                        + "DATE '2020-01-01')").param("t", locataire).param("c", catalogue).param("code", codes[rang])
                        .param("ordre", rang + 1).update();
            }
            jdbc.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) "
                    + "VALUES (:t, 'decision.types-chirurgie', :c)").param("t", locataire).param("c", catalogue).update();
        });
    }
}
