package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.UUID;

/**
 * Données d'essai posées par le propriétaire de la base (hors RLS) : usager du tenant et catalogues des types et résultats
 * désignés pour {@code intervention.types} et {@code intervention.resultats}.
 */
public record DonneesInterventionEssai(JdbcClient proprietaire, UUID locataire) {

    public void usager(UUID patient) {
        proprietaire.sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite) "
                + "VALUES (?, ?, 'Côté', 'Ève', 'COTE', DATE '1940-01-01', 'PROVISOIRE')").params(locataire, patient).update();
    }

    /** Types DESESCALADE, ARRET ; résultats ACCEPTEE, REFUSEE (libellés fr-CA et en-CA), désignés. */
    public void catalogues() {
        catalogue("intervention.types", "DESESCALADE", "Désescalade", "ARRET", "Arrêt du traitement");
        catalogue("intervention.resultats", "ACCEPTEE", "Acceptée", "REFUSEE", "Refusée");
    }

    private void catalogue(String role, String premier, String libellePremier, String second, String libelleSecond) {
        UUID catalogue = UUID.randomUUID();
        proprietaire.sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (?, ?, ?, "
                + "'{\"fr-CA\": \"Catalogue\"}'::jsonb)").params(locataire, catalogue, "c-" + catalogue.toString().substring(0, 8)).update();
        proprietaire.sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                + "VALUES (?, gen_random_uuid(), ?, ?, jsonb_build_object('fr-CA', ?::text, 'en-CA', 'EN'), 1, DATE '2020-01-01'), "
                + "(?, gen_random_uuid(), ?, ?, jsonb_build_object('fr-CA', ?::text), 2, DATE '2020-01-01')")
                .params(locataire, catalogue, premier, libellePremier, locataire, catalogue, second, libelleSecond).update();
        proprietaire.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (?, ?, ?)")
                .params(locataire, role, catalogue).update();
    }

    public int compter(String table) {
        return proprietaire.sql("SELECT count(*)::int FROM " + table + " WHERE locataire_id = ?").params(locataire)
                .query(Integer.class).single();
    }
}
