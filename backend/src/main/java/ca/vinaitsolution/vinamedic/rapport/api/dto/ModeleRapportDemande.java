package ca.vinaitsolution.vinamedic.rapport.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Modèle de rapport : code (création seulement), libellés, et la saisie d'un rapport. */
public record ModeleRapportDemande(String code, Map<String, String> libelles, String type, Map<String, List<String>> filtres,
                                   String regroupement, LocalDate du, LocalDate au, Integer joursGlissants) {
}
