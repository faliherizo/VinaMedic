package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Ligne du temps de l'usager (VM-08) : fenêtre de jours civils et quatre familles datées au jour près, sur un même axe. */
public record LigneTempsReponse(UUID patientId, LocalDate du, LocalDate au, List<SejourLigneTempsReponse> sejours,
                                List<AntibiotiqueLigneTempsReponse> antibiotiques, List<CultureLigneTempsReponse> cultures,
                                List<AnalyseLigneTempsReponse> analyses) {
}
