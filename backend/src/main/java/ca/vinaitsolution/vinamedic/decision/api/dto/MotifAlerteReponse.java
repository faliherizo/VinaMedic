package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.Map;

/** Motif d'un constat : code stable (ex. {@code decision.motif.duree-depassee}) et arguments nommés, traduits par le client. */
public record MotifAlerteReponse(String code, Map<String, String> arguments) {
}
