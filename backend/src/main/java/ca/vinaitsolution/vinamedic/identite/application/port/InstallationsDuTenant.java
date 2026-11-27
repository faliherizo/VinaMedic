package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Installations du tenant (module organisation), pour valider la portée d'une attribution. */
public interface InstallationsDuTenant {

    /** L'identifiant (UUID textuel) désigne-t-il une installation active du tenant ? */
    boolean estActive(LocataireId locataire, String installationId);
}
