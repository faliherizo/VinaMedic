package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.Map;

/** Type de chirurgie du catalogue du tenant : code et libellés fr-CA / en-CA. */
public record TypeChirurgieReponse(String code, Map<String, String> libelles) {
}
