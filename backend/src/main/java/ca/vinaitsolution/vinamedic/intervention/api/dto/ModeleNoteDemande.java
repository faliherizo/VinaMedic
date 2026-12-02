package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.Map;

/** Saisie d'un modèle de note : code (création seulement), libellés, type de document, corps, activation. */
public record ModeleNoteDemande(String code, Map<String, String> libelles, String typeDocument, String corps, Boolean estActif) {
}
