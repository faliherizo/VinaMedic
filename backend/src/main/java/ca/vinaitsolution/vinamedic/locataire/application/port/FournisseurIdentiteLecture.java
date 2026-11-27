package ca.vinaitsolution.vinamedic.locataire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.application.vue.ReglageFournisseurVue;

import java.util.Optional;

/** Fournisseur du tenant, actif ou non (console de l'éditeur). */
public interface FournisseurIdentiteLecture {

    Optional<ReglageFournisseurVue> duLocataire(LocataireId locataire);
}
