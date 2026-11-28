package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.LocalDate;
import java.util.Map;

/** Nouvelle règle et son premier brouillon : code, libellés, puis le contenu d'une version ({@link VersionRegleDemande}). */
public record NouvelleRegleDemande(String code, Map<String, String> libelles, String strategie, Map<String, String> parametres,
                                   String priorite, LocalDate effetDu, Map<String, String> suggestion,
                                   Integer delaiRearmementJours, Boolean estActive) {
}
