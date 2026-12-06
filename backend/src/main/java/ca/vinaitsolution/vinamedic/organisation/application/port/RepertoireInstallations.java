package ca.vinaitsolution.vinamedic.organisation.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Port publié aux autres modules : une installation du tenant, son état d'activité évalué aujourd'hui. */
public interface RepertoireInstallations {

    /** Vide si l'identifiant (UUID textuel) ne désigne aucune installation du tenant. */
    Optional<InstallationVue> installation(LocataireId locataire, String installationId);

    /** Unité de ce code dans l'installation (UUID textuel) du tenant ; vide si l'une ou l'autre est inconnue (ST-01). */
    Optional<UniteVue> unite(LocataireId locataire, String installationId, String codeUnite);

    /** Installations du tenant, par code (référentiel borné à 200) ; choix des filtres d'un tableau (VM-14). */
    List<InstallationVue> installations(LocataireId locataire);

    /** Unités de toutes les installations du tenant, par installation puis code (VM-14). */
    List<UniteVue> unites(LocataireId locataire);

    /**
     * Installations de ces identifiants seulement, par code ; un identifiant inconnu ou d'un autre tenant est omis (VM-27 : nommer les
     * lieux d'une page). Défaut tiré de {@link #installations(LocataireId)} pour les doublures ; l'adaptateur le lit en une requête.
     */
    default List<InstallationVue> installations(LocataireId locataire, Set<UUID> ids) {
        return installations(locataire).stream().filter(installation -> ids.contains(installation.id())).toList();
    }

    /**
     * Unités de ces identifiants seulement, par installation puis code ; un identifiant inconnu ou d'un autre tenant est omis (VM-27).
     * Défaut tiré de {@link #unites(LocataireId)} pour les doublures ; l'adaptateur le lit en une requête.
     */
    default List<UniteVue> unites(LocataireId locataire, Set<UUID> ids) {
        return unites(locataire).stream().filter(unite -> ids.contains(unite.id())).toList();
    }
}
