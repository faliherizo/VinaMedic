package ca.vinaitsolution.vinamedic.rapport.application.service;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Sources de rapport inscrites, une par type (OCP : un type nouveau s'ajoute par une source de plus). */
public final class RegistreSources {

    public static final String FILTRE_INCONNU = "rapport.filtre.inconnu";
    public static final String REGROUPEMENT_INCONNU = "rapport.regroupement.inconnu";
    public static final String TYPE_INDISPONIBLE = "rapport.type.indisponible";

    private final Map<TypeRapport, SourceRapport> sources = new EnumMap<>(TypeRapport.class);

    public RegistreSources(List<SourceRapport> inscrites) {
        inscrites.forEach(source -> sources.put(source.type(), source));
    }

    public List<SourceRapport> toutes() {
        return sources.values().stream().sorted(Comparator.comparing(SourceRapport::type)).toList();
    }

    /** La source du type, après validation des filtres et du regroupement demandés (400 nommant le champ). */
    public SourceRapport pour(CriteresRapport criteres) {
        SourceRapport source = Optional.ofNullable(sources.get(criteres.type()))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("type", TYPE_INDISPONIBLE));
        if (!source.filtres().containsAll(criteres.filtres().valeurs().keySet())) {
            throw ValidationEchouee.surLeChamp("filtres", FILTRE_INCONNU);
        }
        if (criteres.regroupement().filter(regroupement -> !source.regroupements().contains(regroupement)).isPresent()) {
            throw ValidationEchouee.surLeChamp("regroupement", REGROUPEMENT_INCONNU);
        }
        return source;
    }
}
