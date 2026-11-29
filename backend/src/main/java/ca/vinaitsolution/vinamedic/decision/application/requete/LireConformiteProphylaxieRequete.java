package ca.vinaitsolution.vinamedic.decision.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;

/** Conformité de l'antibioprophylaxie des chirurgies dont l'incision tombe du {@code du} au {@code au} inclus (EF-28). */
public record LireConformiteProphylaxieRequete(LocataireId locataire, LocalDate du, LocalDate au) {
}
