package ca.vinaitsolution.vinamedic.parcours.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.parcours.api.dto.ReadmissionsReponse;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionsVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.DelaiReadmission;

import java.util.List;

/** Vues de réadmission (ST-18) → réponse de l'API. */
public final class ReadmissionsMappeur {

    private ReadmissionsMappeur() {
    }

    public static ReadmissionsReponse reponse(ReadmissionsVue vue) {
        return new ReadmissionsReponse(vue.sejoursIndex(), vue.readmissions(), vue.taux().orElse(null), vue.delaiJours(),
                vue.detail().elements().stream().map(ReadmissionsMappeur::ligne).toList(), vue.detail().page(), vue.detail().taille(),
                vue.detail().total(), vue.detail().totalPages());
    }

    /** Installation hors de la portée de l'utilisateur : comptes nuls, aucune ligne (rien ne révèle ses séjours), délai demandé repris. */
    public static ReadmissionsReponse vide(Integer delaiJours, Pagination pagination) {
        return new ReadmissionsReponse(0, 0, null, DelaiReadmission.ouDefaut(delaiJours).jours(), List.of(), pagination.page(), pagination.taille(),
                0, 0);
    }

    private static ReadmissionsReponse.Ligne ligne(ReadmissionVue vue) {
        return new ReadmissionsReponse.Ligne(vue.sejourIndex(), vue.visiteIndex(), vue.sortiLe(), vue.patientId(),
                vue.sejourReadmission().orElse(null), vue.installationReadmission().orElse(null), vue.readmisLe(), vue.joursEcart());
    }
}
