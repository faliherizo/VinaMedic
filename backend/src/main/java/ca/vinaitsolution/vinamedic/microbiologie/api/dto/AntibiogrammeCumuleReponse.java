package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Antibiogramme cumulé (VM-14) : période, seuil appliqué et version des paramètres, nombre total de premiers isolats, lignes
 * (organismes), colonnes (antimicrobiens) et cases ; une molécule non testée sur un organisme n'a pas de case.
 */
public record AntibiogrammeCumuleReponse(LocalDate du, LocalDate au, int seuilMinimal, long versionParametres, int premiersIsolats,
                                         List<OrganismeCumuleReponse> organismes, List<AntimicrobienCumuleReponse> antimicrobiens,
                                         List<CaseCumuleeReponse> cases) {
}
