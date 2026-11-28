package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.time.LocalDate;
import java.util.List;

/** Résultat d'un calcul : jours-présence de la population, total, toutes les lignes ordonnées, administrations non calculables. */
public record ConsommationVue(LocalDate du, LocalDate au, List<String> axes, long joursPresence, IndicateursConsommationVue total,
                              List<LigneConsommationVue> lignes, List<NonCalculableVue> nonCalculables) {

    public ConsommationVue {
        axes = List.copyOf(axes);
        lignes = List.copyOf(lignes);
        nonCalculables = List.copyOf(nonCalculables);
    }
}
