package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql;

/**
 * Référentiel entier publié au calcul de la consommation (VM-07) : deux lectures, les antimicrobiens (index unique
 * {@code (locataire_id, code)}) puis toutes les DDD datées du tenant (clé {@code ddd_reference_pk}), sans N+1.
 */
public final class CatalogueDddSql {

    public static final String ANTIMICROBIENS = "SELECT a.id, a.code, a.libelle_fr, a.libelle_en, a.abreviation, a.code_atc "
            + "FROM pharmacie.antimicrobien a WHERE a.locataire_id = :locataire ORDER BY a.code LIMIT :limite";

    public static final String DDD = "SELECT d.antimicrobien_id, d.voie, d.effet_du, d.quantite, d.unite "
            + "FROM pharmacie.ddd_reference d WHERE d.locataire_id = :locataire ORDER BY d.antimicrobien_id, d.voie, d.effet_du";

    private CatalogueDddSql() {
    }
}
