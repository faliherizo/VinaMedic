package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql;

/** Médecins prescripteurs connus du tenant : un par identifiant, sous le nom de la dernière administration reçue qui le nomme. */
public final class PrescripteursSql {

    public static final String PRESCRIPTEURS = """
            SELECT DISTINCT ON (prescripteur_source) prescripteur_source, prescripteur_nom
            FROM pharmacie.administration
            WHERE locataire_id = :locataire AND prescripteur_source IS NOT NULL
            ORDER BY prescripteur_source, (prescripteur_nom IS NULL), recue_le DESC
            LIMIT :limite
            """;

    private PrescripteursSql() {
    }
}
