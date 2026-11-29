package ca.vinaitsolution.vinamedic.decision.api.dto;

/** Motif de l'annulation d'un cas chirurgical saisi par erreur (1 à 500 caractères). */
public record AnnulationChirurgieDemande(String motif) {
}
