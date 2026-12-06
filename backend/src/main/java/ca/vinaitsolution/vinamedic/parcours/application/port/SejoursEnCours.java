package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.UsagersEnSejourVue;

import java.util.List;
import java.util.Set;

/**
 * Port publié aux listes de travail (VM-09, EF-09, EF-17) : séjours en cours (aucune sortie effective) avec la localisation
 * courante (unité du dernier mouvement effectif) et le contexte clinique traduit (spécialité, motif d'admission). Identifiants en
 * UUID textuels ; un identifiant mal formé ne désigne rien. Au plus {@code limite} séjours (1 à {@value #LIMITE_MAXIMALE}) : au-delà,
 * le lot est marqué {@code depasse} et l'appelant refuse sa lecture (jamais une troncature invisible).
 */
public interface SejoursEnCours {

    int LIMITE_MAXIMALE = 1_000;

    /** Séjours en cours dont le dernier mouvement effectif est dans cette unité, par admission croissante. */
    LotSejoursEnCoursVue dansLUnite(LocataireId locataire, String uniteId, int limite);

    /**
     * Usagers en séjour en cours dont le dernier mouvement effectif est dans l'une de ces unités (VM-26 : filtre par unité des alertes
     * et des interventions), en une lecture qui ne projette que l'identifiant de l'usager ; un identifiant d'unité mal formé ne désigne
     * rien. Au plus {@code limite} usagers : au-delà, l'ensemble est marqué {@code depasse} (l'appelant refuse).
     */
    UsagersEnSejourVue usagersDansLesUnites(LocataireId locataire, Set<String> unites, int limite);

    /** Séjours en cours portant ce code de spécialité (tel que reçu de l'ADT), par admission croissante. */
    LotSejoursEnCoursVue deLaSpecialite(LocataireId locataire, String specialiteCode, int limite);

    /** Dernier séjour (en cours ou non) de chacun de ces usagers (au plus {@value #LIMITE_MAXIMALE}) ; un usager sans séjour est omis. */
    @ReferentielBorne
    List<SejourEnCoursVue> derniersDe(LocataireId locataire, Set<String> patients);

    /** Spécialités distinctes des séjours en cours, traduites, par code (au plus {@value ReferentielBorne#MAXIMUM}). */
    @ReferentielBorne
    List<CliniqueVue.CodeVue> specialitesEnCours(LocataireId locataire);
}
