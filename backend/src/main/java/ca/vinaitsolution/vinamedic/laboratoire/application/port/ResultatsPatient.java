package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;

import java.util.List;

/**
 * Port publié de la ligne du temps (VM-08) : résultats d'un usager dont la version courante a été prélevée dans la période. Un
 * résultat dont la version courante porte une analyse suivie est une série de mesures ; tout autre résultat est une culture. Entrées
 * en types neutres ; un usager mal formé vaut « aucun » ; {@code limite} de 1 à {@value #LIMITE_MAXIMALE} ; au-delà de la limite,
 * {@code HistoriqueTropVolumineux} (code stable), jamais une liste tronquée.
 */
public interface ResultatsPatient {

    /** Rôle du catalogue des analyses suivies (FSC, CRP, créatinine, dosages…), désigné par le tenant (ADR 0049). */
    String ROLE_ANALYSES_SUIVIES = "laboratoire.analyses-suivies";

    int LIMITE_MAXIMALE = 10_000;

    /** Cultures de l'usager, toutes versions, par prélèvement croissant ; au plus {@code limite} résultats. */
    List<CulturePublieeVue> cultures(LocataireId locataire, String patientId, PeriodeResultatsVue periode, int limite);

    /** Mesures suivies de la version courante des résultats de l'usager, par prélèvement croissant ; au plus {@code limite}. */
    List<MesurePublieeVue> mesures(LocataireId locataire, String patientId, PeriodeResultatsVue periode, int limite);
}
