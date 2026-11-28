package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Antibiotique (molécule × voie) sur une période continue bornée à la fenêtre ; débordements avant ou après la fenêtre. */
public record AntibiotiqueLigneTempsReponse(LibelleLigneTempsReponse antimicrobien, String voie, LocalDate debut, LocalDate fin,
                                            boolean commenceAvant, boolean continueApres, List<JourAdministreReponse> jours) {
}
