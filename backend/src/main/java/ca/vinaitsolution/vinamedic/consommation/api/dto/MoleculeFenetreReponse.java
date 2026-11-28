package ca.vinaitsolution.vinamedic.consommation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Molécule de la fenêtre ; {@code ddd} null si aucune de ses administrations n'est calculable. */
public record MoleculeFenetreReponse(MoleculeConsommationReponse molecule, long jours, long administrations, BigDecimal ddd,
                                     long administrationsSansDdd, LocalDate premierJour, LocalDate dernierJour,
                                     List<String> voies) {
}
