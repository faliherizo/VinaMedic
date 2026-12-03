package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.UUID;

/**
 * Paramètres des notes : type d'identifiant imprimé comme NAM (vide : aucun) ; stratégie de dépôt au dossier et destination du moteur
 * d'interface, pour {@code HL7_MDM} seulement (VM-13c).
 */
public record ParametresNotesReponse(UUID typeAssuranceMaladie, String strategieDepot, DestinationDepotReponse destinationDepot) {

    /** Moteur d'interface : hôte, port, TLS. */
    public record DestinationDepotReponse(String hote, int port, boolean estTls) {
    }
}
