package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.RoleVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.UtilisateurVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

import java.util.List;
import java.util.Optional;

/** Projections des accès du tenant. */
public interface AccesLecture {

    @ReferentielBorne
    List<RoleVue> roles(LocataireId locataire);

    Page<UtilisateurVue> utilisateurs(LocataireId locataire, Pagination pagination);

    Optional<UtilisateurVue> utilisateur(LocataireId locataire, UtilisateurId id);

    @ReferentielBorne
    List<AttributionVue> attributions(LocataireId locataire, UtilisateurId utilisateur);

    /** Permissions de l'utilisateur actif de ce sujet ; vide s'il est inconnu ou désactivé. */
    Optional<PermissionsEffectivesVue> permissionsDe(LocataireId locataire, String sujet);
}
