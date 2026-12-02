package ca.vinaitsolution.vinamedic.rapport.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Modèle de rapport préconfiguré. */
public record ModeleRapportReponse(UUID id, String code, Map<String, String> libelles, String type, Map<String, List<String>> filtres,
                                   String regroupement, LocalDate du, LocalDate au, Integer joursGlissants, long version) {
}
