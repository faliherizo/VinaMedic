package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;

import java.time.LocalDate;

/**
 * Port publié à {@code consommation} (VM-07) : présences par unité reconstituées des mouvements effectifs (non annulés) de tous
 * les séjours du tenant qui chevauchent la période (jours inclus). Chaque mouvement court jusqu'au mouvement suivant, exclu ; la
 * sortie clôt le séjour ; sans suivant, la présence est en cours ({@code fin} vide). Au plus {@code limite} présences : au-delà,
 * le lot est marqué {@code depasse} (l'appelant refuse le calcul).
 */
public interface PresencesUnites {

    LotPresencesVue presences(LocataireId locataire, LocalDate du, LocalDate au, int limite);
}
