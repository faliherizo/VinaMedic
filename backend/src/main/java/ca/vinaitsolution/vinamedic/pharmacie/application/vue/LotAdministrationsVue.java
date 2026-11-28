package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.util.List;

/** Administrations lues, au plus la limite demandée ; {@code depasse} : il en existait davantage (le lot est alors incomplet). */
public record LotAdministrationsVue(List<AdministrationPopulationVue> elements, boolean depasse) {

    public LotAdministrationsVue {
        elements = List.copyOf(elements);
    }
}
