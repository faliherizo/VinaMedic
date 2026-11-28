package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;

import java.util.List;

/**
 * Port publié de la ligne du temps (VM-08) : résultats d'un usager. Une culture est classée POSITIVEMENT à la réception (code
 * d'analyse traduit dans le catalogue désigné pour {@value #ROLE_ANALYSES_CULTURE}, jamais un OBR enfant) ; les mesures sont celles
 * des analyses suivies ({@value #ROLE_ANALYSES_SUIVIES}). Un résultat ni culture ni porteur de mesure n'apparaît pas. Entrées
 * en types neutres ; un usager mal formé vaut « aucun » ; {@code limite} de 1 à {@value #LIMITE_MAXIMALE} ; au-delà de la limite,
 * {@code HistoriqueTropVolumineux} (code stable), jamais une liste tronquée.
 */
public interface ResultatsPatient {

    /** Rôle du catalogue des analyses suivies (FSC, CRP, créatinine, dosages…), désigné par le tenant (ADR 0049). */
    String ROLE_ANALYSES_SUIVIES = "laboratoire.analyses-suivies";

    /** Rôle du catalogue des analyses de culture (OBR-4), désigné par le tenant (ADR 0049). */
    String ROLE_ANALYSES_CULTURE = "laboratoire.analyses-culture";

    int LIMITE_MAXIMALE = 10_000;

    /**
     * Cultures à part entière de l'usager dont la version courante a été prélevée dans la période OU dont une version a été reçue dans
     * la période (culture prélevée avant la fenêtre dont le résultat final y arrive), toutes versions, par prélèvement croissant ; au
     * plus {@code limite} résultats.
     */
    List<CulturePublieeVue> cultures(LocataireId locataire, String patientId, PeriodeResultatsVue periode, int limite);

    /** Mesures suivies de la version courante prélevée dans la période, par prélèvement croissant ; au plus {@code limite}. */
    List<MesurePublieeVue> mesures(LocataireId locataire, String patientId, PeriodeResultatsVue periode, int limite);
}
