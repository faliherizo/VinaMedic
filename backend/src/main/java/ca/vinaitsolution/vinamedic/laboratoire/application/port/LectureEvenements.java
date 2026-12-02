package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.LotEvenementsVue;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

/**
 * Lecture des événements positifs (VM-16b) : une ligne par résultat dont la version courante, prélevée dans {@code [debut, fin[},
 * porte une des analyses demandées ; au plus {@code limite}, sinon le lot est marqué {@code depasse}.
 */
public interface LectureEvenements {

    LotEvenementsVue lire(LocataireId locataire, Fenetre fenetre, Set<UUID> analyses, int limite);

    /** Début inclus, fin exclue. */
    record Fenetre(LocalDateTime debut, LocalDateTime fin) {

        public Fenetre {
            java.util.Objects.requireNonNull(debut, "debut");
            java.util.Objects.requireNonNull(fin, "fin");
        }
    }
}
