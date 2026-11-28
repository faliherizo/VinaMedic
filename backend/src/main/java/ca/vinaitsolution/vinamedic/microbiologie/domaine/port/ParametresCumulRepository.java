package ca.vinaitsolution.vinamedic.microbiologie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;

/** Paramètres de l'antibiogramme cumulé du tenant, versions en ajout seul (VM-14). */
public interface ParametresCumulRepository {

    /** Version en vigueur (la dernière), ou les paramètres initiaux (version 0) tant que rien n'est enregistré. */
    ParametresCumul charger(LocataireId locataire);

    /**
     * Ajoute la version courante des paramètres, qui succède à {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente si une autre écriture a déjà pris
     *                                                                                      cette version
     */
    void enregistrer(ParametresCumul parametres, VersionAgregat versionLue);
}
