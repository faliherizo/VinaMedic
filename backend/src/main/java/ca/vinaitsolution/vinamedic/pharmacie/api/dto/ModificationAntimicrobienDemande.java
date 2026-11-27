package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.util.Map;

/** Corps de {@code PUT /api/v1/pharmacie/antimicrobiens/{id}} : la description entière ; le code local ne change pas. */
public record ModificationAntimicrobienDemande(Map<String, String> libelles, String abreviation, String codeAtc) {
}
