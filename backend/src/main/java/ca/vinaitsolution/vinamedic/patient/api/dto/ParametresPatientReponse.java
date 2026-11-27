package ca.vinaitsolution.vinamedic.patient.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Catalogue des sexes désigné (nul : aucun), catalogues à désigner, valeurs du catalogue désigné (ST-13 bis). */
public record ParametresPatientReponse(UUID catalogueSexesId, List<Catalogue> catalogues, List<Valeur> sexes) {

    public record Catalogue(UUID id, String code, Map<String, String> libelles) {
    }

    public record Valeur(UUID id, String code, Map<String, String> libelles, LocalDate effetDu, boolean estEnVigueur) {
    }
}
