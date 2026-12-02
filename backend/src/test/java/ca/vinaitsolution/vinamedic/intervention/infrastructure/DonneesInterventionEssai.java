package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;
import java.util.UUID;

/**
 * Données d'essai posées par le propriétaire de la base (hors RLS) : usager du tenant et catalogues des types et résultats
 * désignés pour {@code intervention.types} et {@code intervention.resultats}.
 */
public record DonneesInterventionEssai(JdbcClient proprietaire, UUID locataire) {

    /** Valeur de catalogue : code, libellé fr-CA, ordre, retirée (effet échu) ou en vigueur. */
    private record Valeur(String code, String libelle, int ordre, boolean estRetiree) {
    }

    public void usager(UUID patient) {
        proprietaire.sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite) "
                + "VALUES (?, ?, 'Côté', 'Ève', 'COTE', DATE '1940-01-01', 'PROVISOIRE')").params(locataire, patient).update();
    }

    /** Types DESESCALADE, ARRET (en vigueur), ANCIEN (retiré) ; résultats ACCEPTEE, REFUSEE ; tous deux désignés. */
    public void catalogues() {
        catalogue("intervention.types", List.of(new Valeur("ARRET", "Arrêt du traitement", 2, false),
                new Valeur("DESESCALADE", "Désescalade", 1, false), new Valeur("ANCIEN", "Ancien", 3, true)));
        catalogue("intervention.resultats", List.of(new Valeur("ACCEPTEE", "Acceptée", 1, false),
                new Valeur("REFUSEE", "Refusée", 2, false)));
    }

    /** VM-13 : types de document NOTE-ATB (en vigueur) et ANCIEN (retiré), désignés pour {@code intervention.types-documents}. */
    public void typesDocuments() {
        catalogue("intervention.types-documents", List.of(new Valeur("NOTE-ATB", "Note d'antibiogouvernance", 1, false),
                new Valeur("ANCIEN", "Ancien", 2, true)));
    }

    private void catalogue(String role, List<Valeur> valeurs) {
        UUID catalogue = UUID.randomUUID();
        proprietaire.sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (?, ?, ?, "
                + "'{\"fr-CA\": \"Catalogue\"}'::jsonb)").params(locataire, catalogue, "c-" + catalogue.toString().substring(0, 8)).update();
        valeurs.forEach(valeur -> proprietaire.sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, "
                + "libelles, ordre, effet_du, effet_au) VALUES (?, gen_random_uuid(), ?, ?, jsonb_build_object('fr-CA', ?::text, "
                + "'en-CA', 'EN'), ?, DATE '2020-01-01', CASE WHEN ? THEN DATE '2021-01-01' END)")
                .params(locataire, catalogue, valeur.code(), valeur.libelle(), valeur.ordre(), valeur.estRetiree()).update());
        proprietaire.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (?, ?, ?)")
                .params(locataire, role, catalogue).update();
    }

    public int compter(String table) {
        return proprietaire.sql("SELECT count(*)::int FROM " + table + " WHERE locataire_id = ?").params(locataire)
                .query(Integer.class).single();
    }
}
