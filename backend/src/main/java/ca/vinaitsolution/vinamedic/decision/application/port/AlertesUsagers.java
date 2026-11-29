package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;

import java.util.Optional;

/**
 * Port publié aux autres modules (VM-10) : alertes ouvertes d'un usager, paginées, et une alerte par identifiant pour les
 * interventions ({@code intervention}, VM-12). Les listes de travail ({@code suivi}, VM-09) lisent plutôt le résumé groupé de
 * {@link ResumesAlertes} (une lecture pour tous les membres d'une liste). Entrées en types neutres ; un identifiant mal
 * formé vaut « aucune » : le port ne renvoie jamais d'erreur de saisie au module appelant.
 */
public interface AlertesUsagers {

    /** Alertes ouvertes (nouvelles, vues, reportées) de l'usager, par rang de priorité puis dernier constat. */
    Page<AlertePublieeVue> ouvertes(LocataireId locataire, String patientId, Pagination pagination);

    Optional<AlertePublieeVue> parId(LocataireId locataire, String alerteId);
}
