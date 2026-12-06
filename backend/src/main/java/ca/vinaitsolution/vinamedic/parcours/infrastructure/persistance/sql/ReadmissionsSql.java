package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql;

/**
 * Réadmissions (ST-18, H-1 et H-2) : séjours index de l'installation sortis dans la période ; pour chacun, la première admission
 * ultérieure du même patient dans tout le tenant, strictement après la sortie et au plus :delai jours plus tard. Requêtes paramétrées,
 * RLS du tenant appliquée par l'adaptateur.
 */
public final class ReadmissionsSql {

    private static final String INDEX = "SELECT s.id, s.patient_id, s.numero_visite, s.sorti_le FROM parcours.sejour s WHERE s.locataire_id = :locataire "
            + "AND s.annule_le IS NULL AND s.installation_id = :installation AND s.sorti_le >= :debut AND s.sorti_le < :fin";
    private static final String APPARIEMENT = "WITH idx AS (" + INDEX + ") SELECT idx.id AS sejour_index, idx.numero_visite, idx.sorti_le, "
            + "idx.patient_id, r.id AS sejour_readmission, r.installation_id, r.admis_le FROM idx JOIN LATERAL (SELECT re.id, re.installation_id, "
            + "re.admis_le FROM parcours.sejour re WHERE re.locataire_id = :locataire AND re.patient_id = idx.patient_id AND re.id <> idx.id AND re.annule_le IS NULL "
            + "AND re.admis_le > idx.sorti_le AND re.admis_le <= idx.sorti_le + make_interval(days => :delai) ORDER BY re.admis_le, re.id LIMIT 1) r ON true";
    public static final String DENOMBREMENT_INDEX = "SELECT count(*) FROM (" + INDEX + ") index_sorti";
    public static final String DENOMBREMENT_READMISSIONS = "SELECT count(*) FROM (" + APPARIEMENT + ") apparie";
    public static final String DETAIL = APPARIEMENT + " ORDER BY idx.sorti_le DESC, idx.id LIMIT :limite OFFSET :decalage";

    private ReadmissionsSql() {
    }
}
