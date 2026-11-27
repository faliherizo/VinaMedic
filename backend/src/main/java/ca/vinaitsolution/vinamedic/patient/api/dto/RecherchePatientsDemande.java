package ca.vinaitsolution.vinamedic.patient.api.dto;

import java.time.LocalDate;

/**
 * Corps de {@code POST /api/v1/patients/recherches}. Les critères sont dans le corps, jamais dans l'URL : une valeur
 * d'identifiant (NAS, NAM) ne doit apparaître ni dans les journaux d'accès ni dans l'historique du navigateur.
 */
public record RecherchePatientsDemande(String nom, LocalDate dateNaissance, IdentifiantRecherche identifiant,
                                       Integer page, Integer taille, String tri) {

    /** Identifiant recherché par valeur exacte. */
    public record IdentifiantRecherche(String codeType, String valeur) {

        @Override
        public String toString() {
            return "IdentifiantRecherche[codeType=" + codeType + ", valeur=***]";
        }
    }
}
