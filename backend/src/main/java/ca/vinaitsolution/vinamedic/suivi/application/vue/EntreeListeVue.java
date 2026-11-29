package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Entrée d'un usager dans une liste après inscription : retrait, annotation, version (ETag). */
public record EntreeListeVue(UUID patientId, boolean estRetire, Optional<String> annotation, long version) {

    @Override
    public String toString() {
        return "EntreeListeVue[patientId=" + patientId + ", estRetire=" + estRetire + ", annotation=***, version=" + version + "]";
    }
}
