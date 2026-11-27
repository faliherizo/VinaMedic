package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.enregistrement;

import java.util.UUID;

/** Forme persistée d'une ligne de {@code patient.identifiant_patient} ; octets chiffrés et empreinte, jamais la valeur. */
public record IdentifiantPatientEnregistrement(UUID id, UUID typeIdentifiantId, UUID installationId,
                                               Protection protection, boolean estUnique) {

    /** Valeur chiffrée, empreinte et masque. */
    public record Protection(byte[] valeurChiffree, byte[] empreinte, int longueur, String suffixeVisible) {
    }
}
