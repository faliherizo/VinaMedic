package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.Map;

/** Antimicrobien testé, libellés et abréviation en vigueur à la lecture (EF-02) ; abréviation null et libellés vides si retiré. */
public record AntimicrobienTesteReponse(String code, String abreviation, Map<String, String> libelles) {
}
