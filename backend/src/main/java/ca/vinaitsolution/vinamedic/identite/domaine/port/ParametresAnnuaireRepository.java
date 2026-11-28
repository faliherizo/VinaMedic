package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresAnnuaire;

/** Annuaire de l'organisme (ADR 0045), écrit sur la version lue (ADR 0040). */
public interface ParametresAnnuaireRepository {

    /** Paramètres du tenant ; jamais enregistrés : initiaux (inactifs, version 0). */
    ParametresAnnuaire charger(LocataireId locataire);

    /** @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente si la version lue n'est plus la courante */
    void enregistrer(ParametresAnnuaire parametres, VersionAgregat versionLue);
}
