package ca.vinaitsolution.vinamedic.organisation.infrastructure.persistance.sql;

/** Structure du tenant publiée aux autres modules (VM-07) : installations puis toutes leurs unités, en deux lectures. */
public final class StructureInstallationsSql {

    public static final String INSTALLATIONS = "SELECT id, code, nom FROM organisation.installation WHERE locataire_id = :locataire "
            + "ORDER BY code LIMIT :limite";

    public static final String UNITES = "SELECT id, installation_id, code, nom FROM organisation.unite WHERE locataire_id = :locataire "
            + "ORDER BY code, id";

    private StructureInstallationsSql() {
    }
}
