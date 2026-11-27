package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Sujet interne du compte rattaché à une identité externe. */
public interface RattachementLecture {

    Optional<String> sujetDuCompte(LocataireId locataire, IdentiteExterneVue identite);
}
