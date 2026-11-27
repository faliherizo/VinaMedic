package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Antimicrobien du référentiel : état et DDD en vigueur aujourd'hui, historique complet des DDD et des périodes de surveillance. */
public record AntimicrobienReponse(UUID id, String code, Map<String, String> libelles, String abreviation, String codeAtc,
                                   String classeAtc, boolean estSousSurveillance, List<DddReponse> dddEnVigueur,
                                   List<DddReponse> historiqueDdd, List<PeriodeSurveillanceReponse> surveillances) {
}
