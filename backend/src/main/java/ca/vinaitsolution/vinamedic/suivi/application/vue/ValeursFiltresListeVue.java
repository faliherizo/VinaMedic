package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.util.List;

/**
 * Valeurs proposées aux filtres d'une liste (VM-26) : médecins, motifs d'admission et spécialités présents parmi ses usagers visibles,
 * sans doublon, triés par code.
 */
public record ValeursFiltresListeVue(List<UsagerListeVue.MedecinVue> medecins, List<UsagerListeVue.CodeVue> motifs,
                                     List<UsagerListeVue.CodeVue> specialites) {

    public ValeursFiltresListeVue {
        medecins = List.copyOf(medecins);
        motifs = List.copyOf(motifs);
        specialites = List.copyOf(specialites);
    }
}
