package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql;

/** Écritures du module patient ; paramètres nommés seulement. */
public final class PatientSql {

    public static final String INSERTION_PATIENT = "INSERT INTO patient.patient (locataire_id, id, nom, prenom, "
            + "nom_normalise, date_naissance, etat_identite, sexe_id) VALUES (:locataire, :id, :nom, :prenom, :nomNormalise, "
            + ":dateNaissance, :etat, :sexe)";

    public static final String INSERTION_IDENTIFIANT = "INSERT INTO patient.identifiant_patient (locataire_id, id, "
            + "patient_id, type_identifiant_id, installation_id, valeur_chiffree, empreinte, longueur, suffixe_visible, "
            + "est_unique) VALUES (:locataire, :id, :patient, :type, :installation, :valeur, :empreinte, :longueur, "
            + ":suffixe, :unique)";

    /** Index d'unicité d'une valeur d'identifiant dans le tenant (voir le changelog du module). */
    public static final String INDEX_VALEUR_UNIQUE = "identifiant_patient_valeur_uk";

    private PatientSql() {
    }
}
