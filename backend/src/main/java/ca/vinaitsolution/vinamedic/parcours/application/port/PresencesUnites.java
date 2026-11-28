package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Port publié aux autres modules (VM-14) : intervalles de présence des séjours dans ces unités (UUID textuels), bornés à la
 * période ; mêmes conventions que {@link CoPresences} (mouvements annulés ignorés, un mouvement court jusqu'au suivant, la sortie
 * clôt, présence en cours prolongée jusqu'à la fin de la période). Un identifiant mal formé ne désigne aucune unité. Au plus
 * {@code limite + 1} intervalles : l'appelant qui en reçoit plus que {@code limite} sait le périmètre trop large (jamais une
 * troncature qu'il ne verrait pas).
 */
public interface PresencesUnites {

    List<PresenceUniteVue> presences(LocataireId locataire, Set<String> unites, Periode periode, int limite);

    /** Période de recherche : début inclus, fin exclue. */
    record Periode(LocalDateTime debut, LocalDateTime fin) {

        public Periode {
            Objects.requireNonNull(debut, "debut");
            Objects.requireNonNull(fin, "fin");
        }
    }
}
