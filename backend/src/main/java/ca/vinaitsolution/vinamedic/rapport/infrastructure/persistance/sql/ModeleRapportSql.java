package ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.sql;

/** Écriture conditionnelle des modèles de rapport (ADR 0040) et compte borné sous verrou du tenant (VM-15). */
public final class ModeleRapportSql {

    public static final String MODIFIER = "UPDATE rapport.modele_rapport SET libelles = CAST(:libelles AS jsonb), type = :type, "
            + "criteres = CAST(:criteres AS jsonb), version = :version, modifie_par = :auteur, modifie_le = :le "
            + "WHERE locataire_id = :locataire AND id = :id AND version = :versionLue";

    public static final String REVISION = "SELECT version, modifie_par, (extract(epoch FROM modifie_le) * 1000)::bigint "
            + "FROM rapport.modele_rapport WHERE locataire_id = :locataire AND id = :id";

    public static final String VERROU = "SELECT 1 FROM pg_advisory_xact_lock(hashtextextended(:cle, 0))";

    public static final String NOMBRE = "SELECT count(*) FROM rapport.modele_rapport WHERE locataire_id = :locataire";

    private ModeleRapportSql() {
    }
}
