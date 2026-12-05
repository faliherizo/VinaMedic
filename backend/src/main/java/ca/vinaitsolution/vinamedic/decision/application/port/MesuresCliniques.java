package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.MesureSuivie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.List;

/**
 * Mesures suivies récentes de l'usager (VM-17) : valeurs numériques des {@value #FENETRE_JOURS} derniers jours, analyse nommée par son
 * code dans le catalogue que le tenant a désigné pour les analyses suivies ; vide si aucun catalogue n'est désigné.
 */
public interface MesuresCliniques {

    int FENETRE_JOURS = 30;

    List<MesureSuivie> recentes(LocataireId locataire, PatientRef patient, LocalDate jour);
}
