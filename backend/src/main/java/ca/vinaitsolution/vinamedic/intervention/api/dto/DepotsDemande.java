package ca.vinaitsolution.vinamedic.intervention.api.dto;

/** Filtres de la liste des dépôts : statut (EN_ATTENTE, DEPOSE, ECHEC), stratégie (HL7_MDM, RECUPERATION) ; page et taille. */
public record DepotsDemande(Integer page, Integer taille, String statut, String strategie) {
}
