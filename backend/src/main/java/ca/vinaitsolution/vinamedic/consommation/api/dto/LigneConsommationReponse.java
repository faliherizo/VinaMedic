package ca.vinaitsolution.vinamedic.consommation.api.dto;

/** Ligne ventilée ; seules les valeurs des axes demandés sont renseignées (les autres null). */
public record LigneConsommationReponse(LieuConsommationReponse installation, LieuConsommationReponse unite,
                                       MoleculeConsommationReponse molecule, String classeAtc, String voie, long joursPresence,
                                       IndicateursConsommationReponse indicateurs, MedecinConsommationReponse medecin) {
}
