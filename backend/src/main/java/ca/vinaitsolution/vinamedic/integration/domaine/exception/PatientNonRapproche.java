package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/**
 * Aucun usager du tenant ne porte les identifiants transmis par un système qui n'inscrit pas d'usager (pharmacie, VM-04) : le
 * message est mis en quarantaine, rejouable une fois l'usager admis — jamais de dossier créé en silence.
 */
public class PatientNonRapproche extends RegleMetierViolee {

    public static final String CODE = "integration.patient.non-rapproche";

    public PatientNonRapproche() {
        super(CODE);
    }
}
