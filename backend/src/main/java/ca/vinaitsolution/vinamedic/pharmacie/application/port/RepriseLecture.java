package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.RepriseVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

import java.util.Optional;

/** Journal des reprises d'un antimicrobien du tenant, les plus récentes d'abord ; vide si l'antimicrobien n'existe pas ici. */
public interface RepriseLecture {

    Optional<Page<RepriseVue>> lister(LocataireId locataire, AntimicrobienId id, Pagination pagination);
}
