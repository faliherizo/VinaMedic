package ca.vinaitsolution.vinamedic.patient.api.dto;

import java.util.UUID;

/** Identifiant saisi : code du type configuré par le tenant, installation émettrice si le type l'exige, valeur. */
public record IdentifiantSaisiDemande(String codeType, UUID installationId, String valeur) {

    @Override
    public String toString() {
        return "IdentifiantSaisiDemande[codeType=" + codeType + ", valeur=***]";
    }
}
