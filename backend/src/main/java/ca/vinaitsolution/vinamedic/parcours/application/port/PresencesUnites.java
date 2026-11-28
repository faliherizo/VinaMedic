package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Port publié aux autres modules (VM-14 antibiogramme cumulé, VM-07 consommation) : intervalles de présence des séjours par unité,
 * bornés à la période ; mêmes conventions que {@link CoPresences} (mouvements annulés ignorés, un mouvement court jusqu'au
 * suivant, la sortie clôt, présence en cours prolongée jusqu'à la fin de la période). Le périmètre est toutes les unités du
 * tenant ou une liste d'unités (UUID textuels ; un identifiant mal formé ne désigne aucune unité). Au plus {@code limite}
 * intervalles : au-delà, le lot est marqué {@code depasse} et l'appelant refuse son calcul (jamais une troncature invisible).
 */
public interface PresencesUnites {

    LotPresencesVue presences(LocataireId locataire, Perimetre perimetre, Periode periode, int limite);

    /** Période de recherche : début inclus, fin exclue. */
    record Periode(LocalDateTime debut, LocalDateTime fin) {

        public Periode {
            Objects.requireNonNull(debut, "debut");
            Objects.requireNonNull(fin, "fin");
        }
    }

    /** Unités retenues : toutes celles du tenant (vide) ou celles de ces identifiants. */
    record Perimetre(Optional<Set<String>> unites) {

        public Perimetre {
            unites = unites.map(Set::copyOf);
        }

        public static Perimetre toutes() {
            return new Perimetre(Optional.empty());
        }

        public static Perimetre unites(Set<String> unites) {
            return new Perimetre(Optional.of(unites));
        }
    }
}
