package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatHistoriqueVue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Port publié aux autres modules (ST-03, simulation) : résultats déjà reçus, dans leur version courante. */
public interface HistoriqueResultats {

    /** Résultats dont la version courante a été prélevée dans {@code [debut, fin[}, au plus {@code limite}. */
    List<ResultatHistoriqueVue> prelevesEntre(LocataireId locataire, LocalDateTime debut, LocalDateTime fin, int limite);

    /**
     * Organismes de la version courante de chacun de ces résultats du tenant (ST-24) ; un résultat inconnu du tenant est absent de la
     * réponse, une culture négative y figure sans organisme. L'appelant borne le nombre de résultats demandés.
     */
    Map<UUID, List<UUID>> organismes(LocataireId locataire, Set<UUID> resultats);

    /** Version courante du résultat de cette origine (système source, identifiant chez la source), s'il a été reçu (VM-05). */
    Optional<ResultatHistoriqueVue> parOrigine(LocataireId locataire, String systemeSource, String identifiantSource);
}
