package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.List;
import java.util.UUID;

/** Antibiogramme d'un isolat, toutes versions par numéro croissant (la dernière est la version courante). */
public record AntibiogrammeReponse(UUID id, UUID resultatId, String identifiantSource, String numeroIsolat,
                                   List<VersionAntibiogrammeReponse> versions) {
}
