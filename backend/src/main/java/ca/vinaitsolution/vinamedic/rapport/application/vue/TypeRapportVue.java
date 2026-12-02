package ca.vinaitsolution.vinamedic.rapport.application.vue;

import java.util.List;
import java.util.Objects;

/** Type de rapport au catalogue : filtres admis et regroupements proposés (EF-04, EF-07). */
public record TypeRapportVue(String type, List<String> filtres, List<String> regroupements) {

    public TypeRapportVue {
        Objects.requireNonNull(type, "type");
        filtres = List.copyOf(filtres);
        regroupements = List.copyOf(regroupements);
    }
}
