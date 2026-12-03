package ca.vinaitsolution.vinamedic.intervention.api.dto;

/** Stratégie de dépôt (AUCUN, HL7_MDM, RECUPERATION) et, pour HL7_MDM, l'hôte, le port et TLS du moteur d'interface (VM-13c). */
public record DepotNotesDemande(String strategie, String hote, Integer port, Boolean estTls) {
}
