package ca.vinaitsolution.vinamedic.identite.api.dto;

/** Délai d'inactivité (obligatoire) et durée absolue d'une session (facultative, plus stricte que celle de la plateforme). */
public record ParametresSessionDemande(Integer inactiviteMinutes, Integer dureeAbsolueMinutes) {
}
