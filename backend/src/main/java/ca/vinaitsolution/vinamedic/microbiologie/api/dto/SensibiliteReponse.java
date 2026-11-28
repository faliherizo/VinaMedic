package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

/** Ligne d'antibiogramme : interprétation {@code S}, {@code I} ou {@code R} ; valeur, unité et méthode null si non transmises. */
public record SensibiliteReponse(AntimicrobienTesteReponse antimicrobien, String interpretation, String valeur, String unite,
                                 String methode) {
}
