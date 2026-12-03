package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

/**
 * Où et comment une note signée est déposée au dossier de l'usager (VM-13c, ADR 0060) : stratégie choisie par le tenant, définie par
 * le code (comme un algorithme), jamais une liste du tenant.
 */
public enum StrategieDepotDossier {
    /** Aucun dépôt automatique : la note s'imprime ou se télécharge en PDF/A. */
    AUCUN,
    /** HL7 MDM^T02 (puis T10) vers le moteur d'interface de l'établissement, par MLLP. */
    HL7_MDM,
    /** Le système de l'établissement récupère le document par l'API et accuse réception. */
    RECUPERATION
}
