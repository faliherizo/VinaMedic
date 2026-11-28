package ca.vinaitsolution.vinamedic.consommation.api.dto;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;

import java.time.LocalDate;
import java.util.List;

/** Consommation d'une population et d'une période (EF-08) : total, lignes ventilées paginées, administrations non calculables. */
public record ConsommationReponse(LocalDate du, LocalDate au, List<String> regrouperPar, long joursPresence,
                                  IndicateursConsommationReponse total, PageReponse<LigneConsommationReponse> lignes,
                                  List<NonCalculableReponse> nonCalculables) {
}
