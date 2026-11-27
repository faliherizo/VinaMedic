package ca.vinaitsolution.vinamedic.patient.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.InstallationRef;

/** Installations du tenant (module organisation), vues par le module patient. */
public interface InstallationsPatient {

    /** Vrai si l'installation existe dans le tenant et est active aujourd'hui. */
    boolean estActive(LocataireId locataire, InstallationRef installation);
}
