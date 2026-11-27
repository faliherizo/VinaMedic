package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql;

/** Projections du module patient ; le tri n'est jamais tiré du texte reçu (liste blanche dans l'adaptateur). */
public final class PatientLectureSql {

    public static final String PATIENT = "SELECT id, nom, prenom, date_naissance, etat_identite, sexe_id FROM patient.patient "
            + "WHERE locataire_id = :locataire AND id = :id";

    /** Identités d'un export nominatif (ST-08), bornées. */
    public static final String IDENTITES = "SELECT id, nom, prenom, date_naissance FROM patient.patient "
            + "WHERE locataire_id = :locataire AND id IN (:patients) ORDER BY nom, prenom, id LIMIT :borne";

    public static final String IDENTIFIANTS = "SELECT id, type_identifiant_id, installation_id, longueur, "
            + "suffixe_visible FROM patient.identifiant_patient WHERE locataire_id = :locataire AND patient_id = :patient "
            + "ORDER BY type_identifiant_id, id";

    /** Lot d'identifiants du tenant par ordre d'identifiant, après le dernier lu (export de portabilité, MT-09 a). */
    public static final String IDENTIFIANTS_SUIVANTS = "SELECT id, patient_id, type_identifiant_id, installation_id, valeur_chiffree, cree_le "
            + "FROM patient.identifiant_patient WHERE locataire_id = :locataire AND id > CAST(:apres AS uuid) ORDER BY id LIMIT :limite";

    public static final String IDENTIFIANT_PROTEGE = "SELECT type_identifiant_id, valeur_chiffree "
            + "FROM patient.identifiant_patient WHERE locataire_id = :locataire AND patient_id = :patient AND id = :id";

    /**
     * Fragments constants assemblés selon les critères présents : un filtre optionnel écrit « :x IS NULL OR … » empêche
     * PostgreSQL d'utiliser un index en plan générique (requête préparée), mesuré à 16 s sur le jeu « volume ».
     */
    public static final String FILTRE_LOCATAIRE = " FROM patient.patient p WHERE p.locataire_id = :locataire";

    /** Préfixe en bornes d'octets : servi par l'index text_pattern_ops même en plan générique (contrairement à LIKE :p). */
    public static final String FILTRE_NOM = " AND p.nom_normalise ~>=~ :debutNom AND p.nom_normalise ~<~ :finNom";

    public static final String FILTRE_NAISSANCE = " AND p.date_naissance = :naissance";

    public static final String FILTRE_IDENTIFIANT = " AND EXISTS (SELECT 1 FROM patient.identifiant_patient i"
            + " WHERE i.locataire_id = p.locataire_id AND i.patient_id = p.id"
            + " AND i.type_identifiant_id = :type AND i.empreinte = :empreinte)";

    public static final String RECHERCHE = "SELECT p.id, p.nom, p.prenom, p.date_naissance, p.etat_identite";

    public static final String DENOMBREMENT = "SELECT count(*)";

    public static final String PAGINATION = " LIMIT :taille OFFSET :decalage";

    private PatientLectureSql() {
    }
}
