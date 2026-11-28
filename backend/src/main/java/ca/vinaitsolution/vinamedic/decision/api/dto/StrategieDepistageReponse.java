package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.util.List;

/** Stratégie livrée, sa nature et ses paramètres déclarés (formulaire de rédaction d'une version). */
public record StrategieDepistageReponse(String code, String nature, List<ParametreStrategieReponse> parametres) {
}
