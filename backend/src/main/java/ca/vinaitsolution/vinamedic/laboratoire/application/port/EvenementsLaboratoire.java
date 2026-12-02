package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ComptesEvenementsVue;

import java.time.LocalDate;
import java.util.Set;

/**
 * Port publié au module {@code rapport} (VM-16b, ADR 0059) : événements issus de résultats sans culture, comme la toxine de
 * <i>C. difficile</i>. Une analyse d'événement est une valeur du catalogue que le tenant désigne pour
 * {@value #ROLE_ANALYSES_EVENEMENT} ; elle est positive quand la valeur observée (OBX-5.1) se traduit dans le catalogue désigné pour
 * {@value #ROLE_RESULTATS_POSITIFS} (jamais une liste du logiciel). Compte le premier événement de chaque usager par analyse dans
 * la période (version courante du résultat, prélevée dans la période), sur le périmètre demandé : séjour présent dans une unité
 * retenue au prélèvement. Un identifiant mal formé ne désigne rien ; au-delà des bornes, {@code depasse} (jamais une troncature).
 */
public interface EvenementsLaboratoire {

    String ROLE_ANALYSES_EVENEMENT = "laboratoire.analyses-evenement";
    String ROLE_RESULTATS_POSITIFS = "laboratoire.resultats-positifs";

    @LectureComposeeBornee(borne = "≤ 10 000 événements positifs et ≤ 10 000 présences sur la période")
    ComptesEvenementsVue compter(LocataireId locataire, LocalDate du, LocalDate au, Criteres criteres);

    /** Analyses d'événement (UUID textuels), sur un périmètre d'installations et d'unités (UUID textuels ; vides : tout le tenant). */
    record Criteres(Set<String> analyses, Set<String> installations, Set<String> unites) {

        public Criteres {
            analyses = Set.copyOf(analyses);
            installations = Set.copyOf(installations);
            unites = Set.copyOf(unites);
        }

        public boolean estToutLeTenant() {
            return installations.isEmpty() && unites.isEmpty();
        }
    }
}
