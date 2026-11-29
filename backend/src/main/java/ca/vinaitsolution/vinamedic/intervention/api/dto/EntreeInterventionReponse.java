package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Entrée de l'historique ({@code CONSIGNATION|SUIVI|CORRECTION}) : jour, instant, nom de l'auteur, valeurs posées (texte :
 * recommandation ou commentaire), motif d'une correction.
 */
public record EntreeInterventionReponse(int rang, String nature, LocalDate datee, Instant le, String par,
                                        ValeurInterventionReponse type, ValeurInterventionReponse resultat, String texte,
                                        String motif) {
}
