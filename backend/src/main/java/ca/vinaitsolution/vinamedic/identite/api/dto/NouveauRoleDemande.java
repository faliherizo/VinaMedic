package ca.vinaitsolution.vinamedic.identite.api.dto;

import java.util.Set;

public record NouveauRoleDemande(String code, String nom, Set<String> permissions) {
}
