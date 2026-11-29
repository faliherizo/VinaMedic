package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.UUID;

/** Entrée d'un usager après inscription : retrait, annotation, version (ETag). */
public record EntreeListeReponse(UUID patientId, boolean estRetire, String annotation, long version) {

    @Override
    public String toString() {
        return "EntreeListeReponse[patientId=" + patientId + ", estRetire=" + estRetire + ", annotation=***, version=" + version + "]";
    }
}
