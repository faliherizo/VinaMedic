package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;

import java.util.ArrayList;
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
     * Séjours en cours de ces unités (VM-26 : filtre par unité des alertes et des interventions), unité par unité dans l'ordre des
     * identifiants ; au plus {@code limite} séjours au total : au-delà, le lot est marqué {@code depasse} (l'appelant refuse).
     */
    default LotSejoursEnCoursVue dansLesUnites(LocataireId locataire, Set<String> unites, int limite) {
        List<SejourEnCoursVue> sejours = new ArrayList<>();
        for (String unite : unites.stream().sorted().toList()) {
            LotSejoursEnCoursVue lot = dansLUnite(locataire, unite, limite);
            sejours.addAll(lot.sejours());
            if (lot.depasse() || sejours.size() > limite) {
                return new LotSejoursEnCoursVue(sejours.subList(0, Math.min(limite, sejours.size())), true);
            }
        }
        return new LotSejoursEnCoursVue(sejours, false);
    }

    /** Séjours en cours portant ce code de spécialité (tel que reçu de l'ADT), par admission croissante. */
    LotSejoursEnCoursVue deLaSpecialite(LocataireId locataire, String specialiteCode, int limite);

    /** Dernier séjour (en cours ou non) de chacun de ces usagers (au plus {@value #LIMITE_MAXIMALE}) ; un usager sans séjour est omis. */
    @ReferentielBorne
    List<SejourEnCoursVue> derniersDe(LocataireId locataire, Set<String> patients);

    /** Spécialités distinctes des séjours en cours, traduites, par code (au plus {@value ReferentielBorne#MAXIMUM}). */
    @ReferentielBorne
    List<CliniqueVue.CodeVue> specialitesEnCours(LocataireId locataire);
}
