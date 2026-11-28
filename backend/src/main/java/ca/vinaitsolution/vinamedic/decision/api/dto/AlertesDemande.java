package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.UUID;

/**
 * Filtres de la liste des alertes : état ({@code NOUVELLE|VUE|REPORTEE|TRAITEE|IMPERTINENTE}), code de priorité, nouvelles du
 * jour seulement, usager ; page et taille. Tous facultatifs.
 */
public record AlertesDemande(Integer page, Integer taille, String etat, String priorite, Boolean nouvellesDuJour,
                             UUID patientId) {
}
