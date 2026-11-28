package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Une sensibilité désigne (OBX-4) un isolat dont aucune OBX ne donne l'organisme : impossible de la rattacher. */
public class OrganismeInconnu extends RegleMetierViolee {

    public static final String CODE = "microbiologie.isolat.organisme-inconnu";

    public OrganismeInconnu() {
        super(CODE);
    }
}
