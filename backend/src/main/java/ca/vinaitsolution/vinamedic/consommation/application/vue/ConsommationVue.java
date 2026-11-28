package ca.vinaitsolution.vinamedic.consommation.application.vue;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;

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

    /** Une page des lignes calculées : l'écran pagine le résultat, jamais le calcul (le total porte sur toute la population). */
    public Page<LigneConsommationVue> page(Pagination pagination) {
        int debut = Math.min(pagination.decalage(), lignes.size());
        return new Page<>(lignes.subList(debut, Math.min(debut + pagination.taille(), lignes.size())), pagination.page(),
                pagination.taille(), lignes.size());
    }
}
