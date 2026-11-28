package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Règle de dépistage, sa version d'agrégat (ETag) et toutes ses versions par numéro croissant (EF-19). */
public record RegleDepistageReponse(UUID id, String code, Map<String, String> libelles, long version,
                                    List<VersionRegleReponse> versions) {
}
