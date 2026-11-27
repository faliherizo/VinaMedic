package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql;

/** Données d'une déclaration externe (ST-07 c) : paramètres nommés seulement, tenant toujours filtré (la RLS reste le second rideau). */
public final class DonneesDeclarationSql {

    public static final String PATIENT = "SELECT date_naissance, sexe_id FROM patient.patient WHERE locataire_id = :locataire AND id = :patient";
    /** Identifiant rattaché à l'installation du cas (numéro de dossier, H-7) : le plus ancien, à égalité le plus petit identifiant. */
    public static final String DOSSIER = "SELECT type_identifiant_id, valeur_chiffree FROM patient.identifiant_patient "
            + "WHERE locataire_id = :locataire AND patient_id = :patient AND installation_id = :installation ORDER BY cree_le, id LIMIT 1";

    private DonneesDeclarationSql() {
    }
}
