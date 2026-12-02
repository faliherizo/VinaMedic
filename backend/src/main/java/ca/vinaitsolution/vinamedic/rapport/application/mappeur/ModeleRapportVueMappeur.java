package ca.vinaitsolution.vinamedic.rapport.application.mappeur;

import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeModele;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;

import java.util.Map;
import java.util.stream.Collectors;

/** Vue lue d'un modèle de rapport : valeurs de chaque filtre triées, période fixe ou glissante. */
public final class ModeleRapportVueMappeur {

    private ModeleRapportVueMappeur() {
    }

    public static ModeleRapportVue vue(ModeleRapport modele) {
        ModeleRapport.Definition definition = modele.definition();
        PeriodeModele periode = definition.periode();
        return new ModeleRapportVue(modele.identite().id().valeur(), modele.identite().code().valeur(), definition.libelles().parLangue(),
                definition.criteres().type().name(), definition.criteres().filtres().valeurs().entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> entree.getValue().stream().sorted().toList())),
                definition.criteres().regroupement(), new ModeleRapportVue.Periode(periode.fixe().map(PeriodeRapport::du),
                periode.fixe().map(PeriodeRapport::au), periode.joursGlissants()), modele.revision().version().numero());
    }
}
