package ca.vinaitsolution.vinamedic.rapport.api.dto;

import java.util.Map;

/** Valeur proposée à un filtre de rapport (VM-15b) : la valeur à envoyer au calcul et ses libellés par langue. */
public record ValeurFiltreReponse(String valeur, Map<String, String> libelles) {
}
