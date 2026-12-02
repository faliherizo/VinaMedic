package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql;

/** Lectures du port publié {@code DonneesNotePatient} (VM-13) ; le dossier reprend {@link DonneesDeclarationSql#DOSSIER}. */
public final class DonneesNoteSql {

    public static final String PATIENT = "SELECT nom, prenom, date_naissance, sexe_id FROM patient.patient "
            + "WHERE locataire_id = :locataire AND id = :patient";
    /** Identifiant de l'usager du type désigné comme NAM : le plus ancien, à égalité le plus petit identifiant. */
    public static final String PAR_TYPE = "SELECT type_identifiant_id, valeur_chiffree FROM patient.identifiant_patient "
            + "WHERE locataire_id = :locataire AND patient_id = :patient AND type_identifiant_id = :type ORDER BY cree_le, id LIMIT 1";

    private DonneesNoteSql() {
    }
}
