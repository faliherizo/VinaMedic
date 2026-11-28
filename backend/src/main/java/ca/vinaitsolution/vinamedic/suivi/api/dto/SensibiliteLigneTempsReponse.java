package ca.vinaitsolution.vinamedic.suivi.api.dto;

/** Interprétation {@code S}, {@code I} ou {@code R} d'un antimicrobien. */
public record SensibiliteLigneTempsReponse(LibelleLigneTempsReponse antimicrobien, String interpretation) {
}
