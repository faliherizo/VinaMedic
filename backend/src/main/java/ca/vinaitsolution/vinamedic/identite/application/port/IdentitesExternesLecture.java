package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.vue.IdentiteExterneRattacheeVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

import java.util.List;

public interface IdentitesExternesLecture {

    @ReferentielBorne
    List<IdentiteExterneRattacheeVue> duCompte(LocataireId locataire, UtilisateurId utilisateur);
}
