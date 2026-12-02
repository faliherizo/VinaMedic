package ca.vinaitsolution.vinamedic.microbiologie.application.mappeur;

import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.OptionsCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue.ValeurNommee;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Filtres demandés → périmètre nommé d'un export (VM-14b) : chaque identifiant est remplacé par la valeur proposée aux filtres
 * (installation, unité, type de spécimen, organisme) ; un identifiant qui ne correspond à aucune valeur en vigueur reste écrit tel
 * quel, pour que le fichier ne taise jamais un filtre appliqué.
 */
public final class PerimetreCumulMappeur {

    private PerimetreCumulMappeur() {
    }

    public static PerimetreCumulVue perimetre(CriteresCumul criteres, OptionsCumulVue options) {
        Map<UUID, ValeurNommee> installations = options.installations().stream().collect(Collectors.toMap(installation ->
                installation.id(), installation -> new ValeurNommee(installation.code(), Map.of("fr-CA", installation.nom()))));
        Map<UUID, ValeurNommee> unites = options.unites().stream().collect(Collectors.toMap(unite -> unite.id(),
                unite -> new ValeurNommee(unite.code(), Map.of("fr-CA", unite.nom()))));
        Map<UUID, ValeurNommee> specimens = options.typesSpecimen().stream().collect(Collectors.toMap(valeur -> valeur.id(),
                valeur -> new ValeurNommee(valeur.code(), valeur.libelles())));
        Map<UUID, ValeurNommee> organismes = options.organismes().stream().collect(Collectors.toMap(valeur -> valeur.id(),
                valeur -> new ValeurNommee(valeur.code(), valeur.libelles())));
        return new PerimetreCumulVue(nommer(criteres.installations(), installations), nommer(criteres.unites(), unites),
                nommer(criteres.typesSpecimen(), specimens), nommer(criteres.organismes(), organismes), criteres.antimicrobiens(),
                criteres.classesAtc());
    }

    private static List<ValeurNommee> nommer(List<UUID> identifiants, Map<UUID, ValeurNommee> proposees) {
        Function<UUID, ValeurNommee> inconnue = identifiant -> new ValeurNommee(identifiant.toString(), Map.of());
        return identifiants.stream().map(identifiant -> proposees.getOrDefault(identifiant, inconnue.apply(identifiant))).toList();
    }
}
