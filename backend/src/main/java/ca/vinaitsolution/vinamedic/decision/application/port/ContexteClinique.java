package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;

/**
 * Contexte clinique d'un usager le jour de l'évaluation, constitué à partir des ports publiés de {@code pharmacie} et de
 * {@code microbiologie} : prises en vigueur des {@value #HORIZON_JOURS} derniers jours des seules molécules sous surveillance
 * ce jour-là (EF-24), antibiogrammes prélevés sur la même période et chirurgies non annulées (VM-11). Borné (ADR 0048).
 */
public interface ContexteClinique {

    int HORIZON_JOURS = 90;

    ContexteUsager contexte(LocataireId locataire, PatientRef patient, LocalDate jour);
}
