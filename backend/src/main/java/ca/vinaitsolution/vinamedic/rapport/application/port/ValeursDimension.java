package ca.vinaitsolution.vinamedic.rapport.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;

import java.util.List;
import java.util.Set;

/**
 * Valeurs proposées aux filtres d'une ou de plusieurs dimensions (VM-15b, OCP : une stratégie par famille, lue au port publié du
 * module propriétaire) ; une liste bornée — un référentiel du tenant, jamais des données cliniques.
 */
public interface ValeursDimension {

    /** Noms des filtres servis ({@code installations}, {@code molecules}…). */
    Set<String> dimensions();

    List<ValeurFiltreVue> valeurs(LocataireId locataire, String dimension);
}
