package ca.vinaitsolution.vinamedic.laboratoire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le résultat a atteint le nombre maximal de versions (borne de ressources). */
public class VersionsEpuisees extends RegleMetierViolee {

    public static final String CODE = "laboratoire.resultat.versions-epuisees";

    public VersionsEpuisees() {
        super(CODE);
    }
}
