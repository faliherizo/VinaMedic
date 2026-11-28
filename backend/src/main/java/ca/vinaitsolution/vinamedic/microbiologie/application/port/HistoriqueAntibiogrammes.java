package ca.vinaitsolution.vinamedic.microbiologie.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammePublieVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PeriodePrelevementVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreIsolatsVue;

import java.util.List;

/**
 * Port publié aux autres modules (VM-05) : antibiogrammes reçus, dans leur version courante, par ordre de prélèvement. Entrées en
 * types neutres ; un identifiant mal formé vaut « aucun résultat » ; {@code limite} est bornée de 1 à {@value #LIMITE_MAXIMALE} ;
 * au-delà de la limite, {@code HistoriqueTropVolumineux} (code stable), jamais une liste tronquée. Les isolats retirés (version
 * {@code RETIRE}) ne sont pas des isolats testés.
 */
public interface HistoriqueAntibiogrammes {

    int LIMITE_MAXIMALE = 10_000;

    /** Antibiogrammes de l'usager dont la version courante a été prélevée dans la période (ligne du temps, VM-08). */
    List<AntibiogrammePublieVue> duPatient(LocataireId locataire, String patientId, PeriodePrelevementVue periode, int limite);

    /** Isolats testés dont la version courante a été prélevée dans la période et le périmètre (antibiogrammes cumulés, VM-14). */
    List<AntibiogrammePublieVue> isolatsTestes(LocataireId locataire, PerimetreIsolatsVue perimetre, int limite);
}
