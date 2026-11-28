package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.List;

/** Série d'une analyse suivie (FSC, CRP, créatinine, dosage…), dans l'ordre du catalogue désigné par le tenant. */
public record AnalyseLigneTempsReponse(LibelleLigneTempsReponse analyse, List<MesureLigneTempsReponse> mesures) {
}
