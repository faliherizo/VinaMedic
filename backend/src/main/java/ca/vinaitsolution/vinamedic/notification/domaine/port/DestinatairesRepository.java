package ca.vinaitsolution.vinamedic.notification.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.notification.domaine.entite.Destinataires;

/** Destinataires du tenant : une désignation par tenant, aucune par défaut. */
public interface DestinatairesRepository {

    Destinataires charger(LocataireId locataire);

    void enregistrer(Destinataires destinataires);
}
