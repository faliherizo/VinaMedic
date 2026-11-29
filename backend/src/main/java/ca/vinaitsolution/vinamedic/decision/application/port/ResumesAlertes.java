package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.ResumeAlertesVue;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux listes de travail (VM-09, EF-17 « usager en alerte ») : pour chaque usager (UUID textuel), le résumé de ses alertes
 * ouvertes (nouvelles, vues, reportées) en une lecture groupée. Un usager sans alerte ouverte, ou mal formé, est absent du résultat.
 * Au plus {@value #BORNE} usagers par appel ; {@code jour} est celui de l'horloge (« nouvelle du jour »).
 */
public interface ResumesAlertes {

    int BORNE = 1_000;

    Map<UUID, ResumeAlertesVue> ouvertes(LocataireId locataire, Set<String> patients, LocalDate jour);
}
