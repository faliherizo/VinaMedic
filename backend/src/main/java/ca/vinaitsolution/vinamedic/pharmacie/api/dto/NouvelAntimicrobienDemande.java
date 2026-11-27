package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.util.Map;

/** Corps de {@code POST /api/v1/pharmacie/antimicrobiens} : code local, libellés par langue, abréviation, code ATC de niveau 5. */
public record NouvelAntimicrobienDemande(String code, Map<String, String> libelles, String abreviation, String codeAtc) {
}
