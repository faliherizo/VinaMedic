package ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.rapport.application.service.RegistreSources;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TypeRapportVue;

import java.util.List;

/** Types de rapport du catalogue : filtres admis et regroupements de chacun (EF-04, EF-07). */
public class ListerTypesRapportGestionnaire {

    private final RegistreSources sources;

    public ListerTypesRapportGestionnaire(RegistreSources sources) {
        this.sources = sources;
    }

    @ReferentielBorne
    public List<TypeRapportVue> traiter() {
        return sources.toutes().stream().map(source -> new TypeRapportVue(source.type().name(), source.filtres(), source.regroupements()))
                .toList();
    }
}
