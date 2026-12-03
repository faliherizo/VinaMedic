package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.sql;

/** Écritures conditionnelles des modèles et des notes (ADR 0040) et comptes bornés sous verrou (VM-13). */
public final class NotesSql {

    /** Nouvelle définition du modèle sur la version lue : verrouille la ligne jusqu'à la fin de la transaction. */
    public static final String MODELE = "UPDATE intervention.modele_note SET libelles = CAST(:libelles AS jsonb), "
            + "type_document = :typeDocument, corps = :corps, est_actif = :estActif, version = :version, modifie_par = :auteur, "
            + "modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    public static final String REVISION_MODELE = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM intervention.modele_note WHERE locataire_id = :locataire AND id = :id";

    /** Compte de versions et révision de la note, sur la version lue. */
    public static final String NOTE = "UPDATE intervention.note SET versions = :versions, version = :version, modifie_par = :auteur, "
            + "modifie_le = :le WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    public static final String REVISION_NOTE = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM intervention.note WHERE locataire_id = :locataire AND id = :id";

    /**
     * Sérialise les créations d'un tenant (modèles) ou d'une intervention (notes) jusqu'à la fin de la transaction, pour que la borne
     * comptée ensuite soit vraie en concurrence.
     */
    public static final String VERROU = "SELECT 1 FROM pg_advisory_xact_lock(hashtextextended(:cle, 0))";

    public static final String MODELES = "SELECT count(*) FROM intervention.modele_note WHERE locataire_id = :locataire";

    public static final String NOTES = "SELECT count(*) FROM intervention.note WHERE locataire_id = :locataire "
            + "AND intervention_id = :intervention";

    public static final String PARAMETRES = "SELECT type_assurance_maladie, strategie_depot, destination_hote, destination_port, "
            + "destination_tls, strategie_signature FROM intervention.parametres_notes WHERE locataire_id = :locataire";

    public static final String ENREGISTRER_PARAMETRES = "INSERT INTO intervention.parametres_notes (locataire_id, type_assurance_maladie, "
            + "strategie_depot, destination_hote, destination_port, destination_tls, strategie_signature) VALUES (:locataire, :type, "
            + ":strategie, :hote, :port, :tls, :signature) ON CONFLICT (locataire_id) DO UPDATE SET "
            + "type_assurance_maladie = EXCLUDED.type_assurance_maladie, strategie_signature = EXCLUDED.strategie_signature, "
            + "strategie_depot = EXCLUDED.strategie_depot, destination_hote = EXCLUDED.destination_hote, "
            + "destination_port = EXCLUDED.destination_port, destination_tls = EXCLUDED.destination_tls";

    private NotesSql() {
    }
}
