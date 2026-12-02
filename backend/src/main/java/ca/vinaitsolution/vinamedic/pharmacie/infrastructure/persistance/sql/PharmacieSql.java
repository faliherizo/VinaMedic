package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql;

/**
 * Lectures du référentiel des antimicrobiens (CQRS, ADR 0003) : requêtes paramétrées à nombre constant par page (aucun N+1), qui
 * calculent l'état à une date sans reconstituer d'agrégat. Plans commentés dans docs/stories/VM-01.md (EXPLAIN).
 */
public final class PharmacieSql {

    /** Total du tenant, pour la pagination. */
    public static final String TOTAL = "SELECT count(*) FROM pharmacie.antimicrobien WHERE locataire_id = :locataire";

    /** Colonnes d'un antimicrobien lu, avec sa version et son état « sous surveillance » à la date de référence. */
    private static final String ANTIMICROBIEN_A_LA_REFERENCE = "SELECT a.id, a.code, a.libelle_fr, a.libelle_en, a.abreviation, "
            + "a.code_atc, a.version, EXISTS (SELECT 1 FROM pharmacie.periode_surveillance p WHERE p.locataire_id = a.locataire_id "
            + "AND p.antimicrobien_id = a.id AND p.debut <= :reference AND (p.fin IS NULL OR p.fin > :reference)) "
            + "AS sous_surveillance FROM pharmacie.antimicrobien a WHERE a.locataire_id = :locataire ";

    /** Une page triée par code (index unique (locataire_id, code)). */
    public static final String PAGE = ANTIMICROBIEN_A_LA_REFERENCE + "ORDER BY a.code LIMIT :taille OFFSET :decalage";

    /** Un antimicrobien (clé primaire). */
    public static final String UN = ANTIMICROBIEN_A_LA_REFERENCE + "AND a.id = :id";

    /**
     * Historique des DDD des antimicrobiens de la page ; {@code en_vigueur} marque, par voie, la DDD de date d'effet la plus récente
     * qui ne dépasse pas la date de référence.
     */
    public static final String DDD_DE_LA_PAGE = "SELECT d.antimicrobien_id, d.voie, d.effet_du, d.quantite, d.unite, "
            + "d.effet_du = max(d.effet_du) FILTER (WHERE d.effet_du <= :reference) "
            + "OVER (PARTITION BY d.antimicrobien_id, d.voie) AS en_vigueur FROM pharmacie.ddd_reference d "
            + "WHERE d.locataire_id = :locataire AND d.antimicrobien_id IN (:ids) ORDER BY d.antimicrobien_id, d.voie, d.effet_du";

    /** Périodes de surveillance des antimicrobiens de la page, dans l'ordre chronologique. */
    public static final String PERIODES_DE_LA_PAGE = "SELECT p.antimicrobien_id, p.debut, p.fin FROM pharmacie.periode_surveillance p "
            + "WHERE p.locataire_id = :locataire AND p.antimicrobien_id IN (:ids) ORDER BY p.antimicrobien_id, p.debut";

    /** Antimicrobien d'un code (port publié). */
    public static final String PAR_CODE = "SELECT a.id, a.code, a.libelle_fr, a.libelle_en, a.abreviation, a.code_atc "
            + "FROM pharmacie.antimicrobien a WHERE a.locataire_id = :locataire AND a.code = :code";

    /** DDD d'une voie en vigueur à une date (port publié) : la plus récente qui ne dépasse pas le jour. */
    public static final String DDD_EN_VIGUEUR = "SELECT d.voie, d.effet_du, d.quantite, d.unite FROM pharmacie.ddd_reference d "
            + "JOIN pharmacie.antimicrobien a ON a.locataire_id = d.locataire_id AND a.id = d.antimicrobien_id "
            + "WHERE a.locataire_id = :locataire AND a.code = :code AND d.voie = :voie AND d.effet_du <= :jour "
            + "ORDER BY d.effet_du DESC LIMIT 1";

    /** La molécule de ce code est-elle sous surveillance ce jour-là (port publié) ? */
    public static final String SOUS_SURVEILLANCE = "SELECT EXISTS (SELECT 1 FROM pharmacie.periode_surveillance p "
            + "JOIN pharmacie.antimicrobien a ON a.locataire_id = p.locataire_id AND a.id = p.antimicrobien_id "
            + "WHERE a.locataire_id = :locataire AND a.code = :code AND p.debut <= :jour AND (p.fin IS NULL OR p.fin > :jour))";

    /** L'antimicrobien existe-t-il dans le tenant (journal des reprises : 404 sinon) ? */
    public static final String EXISTE = "SELECT EXISTS (SELECT 1 FROM pharmacie.antimicrobien WHERE locataire_id = :locataire "
            + "AND id = :id)";

    /** Nombre d'entrées du journal des reprises d'un antimicrobien. */
    public static final String REPRISES_TOTAL = "SELECT count(*) FROM pharmacie.reprise_referentiel WHERE locataire_id = :locataire "
            + "AND antimicrobien_id = :id";

    /** Une page du journal des reprises, les plus récentes d'abord (index sur le tenant, l'antimicrobien et l'instant). */
    public static final String REPRISES_PAGE = "SELECT nature, voie, date_effet, quantite_avant, unite_avant, quantite_apres, "
            + "unite_apres, fin_avant, motif, auteur, le FROM pharmacie.reprise_referentiel WHERE locataire_id = :locataire "
            + "AND antimicrobien_id = :id ORDER BY le DESC, id LIMIT :taille OFFSET :decalage";

    private PharmacieSql() {
    }
}
