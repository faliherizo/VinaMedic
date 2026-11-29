package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le tenant n'a pas désigné ses catalogues des types ou des résultats d'intervention : 422. */
public class CataloguesNonDesignes extends RegleMetierViolee {

    public static final String CODE = "intervention.parametres.catalogues-non-designes";

    public CataloguesNonDesignes() {
        super(CODE);
    }
}
