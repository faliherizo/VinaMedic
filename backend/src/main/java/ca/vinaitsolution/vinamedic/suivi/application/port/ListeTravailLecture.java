package ca.vinaitsolution.vinamedic.suivi.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;

import java.util.Optional;
import java.util.Set;

/** Lecture des listes du tenant (CQRS), par nom puis identifiant. */
public interface ListeTravailLecture {

    /**
     * Listes visibles : toutes, ou (portée d'installation de l'utilisateur) les listes de spécialité, les listes personnelles et
     * les listes de ces seules unités (UUID textuels).
     */
    Page<ListeTravailVue> lister(LocataireId locataire, Optional<Set<String>> unitesVisibles, Pagination pagination);
}
