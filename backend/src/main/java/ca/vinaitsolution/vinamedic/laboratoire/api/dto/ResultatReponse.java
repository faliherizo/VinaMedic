package ca.vinaitsolution.vinamedic.laboratoire.api.dto;

import java.util.List;
import java.util.UUID;

/** Résultat et toutes ses versions ; la dernière est la version courante. */
public record ResultatReponse(UUID id, String systemeSource, String identifiantSource, List<VersionResultatReponse> versions) {
}
