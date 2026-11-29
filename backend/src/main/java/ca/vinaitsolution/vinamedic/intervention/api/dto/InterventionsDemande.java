package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.UUID;

/** Filtres de la liste : usager, code de type, code de résultat, en attente seulement (sans résultat) ; page et taille. */
public record InterventionsDemande(Integer page, Integer taille, UUID patientId, String type, String resultat, Boolean enAttente) {
}
