package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.util.List;

/** Valeurs proposées aux filtres de la consommation. */
public record DimensionsConsommationReponse(List<InstallationDimensionReponse> installations,
                                            List<MoleculeConsommationReponse> molecules, List<String> classesAtc,
                                            List<String> voies) {
}
