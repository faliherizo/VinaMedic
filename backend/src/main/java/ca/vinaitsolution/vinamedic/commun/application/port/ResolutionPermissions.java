package ca.vinaitsolution.vinamedic.commun.application.port;

import ca.vinaitsolution.vinamedic.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Permissions d'un utilisateur du tenant, résolues côté serveur à chaque requête (MT-07, module identite). */
public interface ResolutionPermissions {

    PermissionsEffectivesVue permissions(LocataireId locataire, String sujet);
}
