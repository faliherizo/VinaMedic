package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

/** État d'un dépôt (VM-13c) : en attente d'envoi ou de récupération, déposé (accusé reçu), en échec (rejouable). */
public enum StatutDepotDossier {
    EN_ATTENTE,
    DEPOSE,
    ECHEC
}
