package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** L'antibiogramme a atteint le nombre maximal de versions (borne de ressources). */
public class VersionsEpuisees extends RegleMetierViolee {

    public static final String CODE = "microbiologie.antibiogramme.versions-epuisees";

    public VersionsEpuisees() {
        super(CODE);
    }
}
