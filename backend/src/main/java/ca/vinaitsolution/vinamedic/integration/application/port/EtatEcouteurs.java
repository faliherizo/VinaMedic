package ca.vinaitsolution.vinamedic.integration.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.vue.EcouteurVue;

import java.util.List;

/** État des écouteurs MLLP du tenant (ST-15 règle 11) : déclarés par l'exploitant, en nombre borné par la configuration de l'installation. */
public interface EtatEcouteurs {

    List<EcouteurVue> ecouteurs(LocataireId locataire);
}
