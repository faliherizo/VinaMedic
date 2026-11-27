package ca.vinaitsolution.vinamedic.commun.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Licences nommées utilisées par un tenant : ses utilisateurs actifs (MT-10 b, ADR 0020). Un décompte, jamais une identité. */
public interface LicencesActives {

    long actives(LocataireId locataire);
}
