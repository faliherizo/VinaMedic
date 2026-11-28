package ca.vinaitsolution.vinamedic.microbiologie.domaine.service;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.OrganismeInconnu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.IsolatClasse;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ObservationSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reconnaît les isolats et leurs sensibilités dans les OBX d'un groupe OBR (contrat HL7 de VM-05, §3).
 * <ul>
 *   <li>Isolat : OBX dont le code est un code d'observation d'organisme du tenant, numérotée par OBX-4 ({@code 1} par défaut).</li>
 *   <li>Sensibilité : OBX d'un autre code dont l'interprétation OBX-8 est {@code S}, {@code I} ou {@code R} (table HL7 0078, ensemble
 *   de l'antibiogramme). Les autres indicateurs (A, N, H, L…) sont ceux de l'hématologie ou de la biochimie : ils ne déclenchent
 *   rien. Une catégorie que la norme ajoute (SDD, NS) n'est pas lue (Q-04, ADR 0043).</li>
 * </ul>
 * Dans un groupe ordinaire, la sensibilité porte OBX-4 ; son isolat est OBX-4, ou sa partie avant le premier point ({@code 1.2} →
 * {@code 1}). Dans un OBR enfant, l'isolat est celui du parent (OBR-26). Une sensibilité qu'aucun isolat ne porte n'est jamais
 * ignorée en silence : {@link OrganismeInconnu}.
 */
public final class ClassementObservations {

    private static final Set<String> CATEGORIES = Set.of("S", "I", "R");

    private ClassementObservations() {
    }

    /** Isolats d'un groupe ordinaire qui portent au moins une sensibilité, dans l'ordre du message. */
    public static List<IsolatClasse> classer(List<ObservationSource> observations, Collection<String> codesOrganisme) {
        Map<String, String> isolats = new LinkedHashMap<>();
        observations.stream().filter(observation -> estOrganisme(observation, codesOrganisme))
                .forEach(observation -> isolats.putIfAbsent(numero(observation.sousIdentifiant()), observation.valeur()));
        Map<String, List<ObservationSource>> sensibilites = new LinkedHashMap<>();
        observations.stream().filter(observation -> estSensibilite(observation, codesOrganisme))
                .forEach(observation -> sensibilites.computeIfAbsent(isolat(observation.sousIdentifiant(), isolats),
                        cle -> new ArrayList<>()).add(observation));
        return sensibilites.entrySet().stream().map(entree -> new IsolatClasse(new NumeroIsolat(entree.getKey()),
                isolats.get(entree.getKey()), entree.getValue())).toList();
    }

    /** Sensibilités d'un OBR enfant, rattachées à l'isolat parent (OBR-26.2, OBR-26.3) ; vide s'il n'en porte aucune. */
    public static List<IsolatClasse> classerEnfant(List<ObservationSource> observations, Collection<String> codesOrganisme,
                                                   String isolatParent, String organismeParent) {
        List<ObservationSource> sensibilites = observations.stream()
                .filter(observation -> !codesOrganisme.contains(observation.code())
                        && CATEGORIES.contains(observation.interpretation())).toList();
        if (sensibilites.isEmpty()) {
            return List.of();
        }
        if (organismeParent.isEmpty()) {
            throw new OrganismeInconnu();
        }
        return List.of(new IsolatClasse(new NumeroIsolat(numero(isolatParent)), organismeParent, sensibilites));
    }

    /** Numéros des isolats que le groupe déclare (OBX d'organisme), sensibilités ou non : le reste est retiré (ADR 0043). */
    public static Set<String> isolatsDeclares(List<ObservationSource> observations, Collection<String> codesOrganisme) {
        Set<String> numeros = new LinkedHashSet<>();
        observations.stream().filter(observation -> estOrganisme(observation, codesOrganisme))
                .forEach(observation -> numeros.add(numero(observation.sousIdentifiant())));
        return Set.copyOf(numeros);
    }

    private static boolean estOrganisme(ObservationSource observation, Collection<String> codesOrganisme) {
        return codesOrganisme.contains(observation.code()) && !observation.valeur().isEmpty();
    }

    private static boolean estSensibilite(ObservationSource observation, Collection<String> codesOrganisme) {
        return !codesOrganisme.contains(observation.code()) && !observation.sousIdentifiant().isEmpty()
                && CATEGORIES.contains(observation.interpretation());
    }

    private static String numero(String sousIdentifiant) {
        return sousIdentifiant.isEmpty() ? NumeroIsolat.PAR_DEFAUT : sousIdentifiant;
    }

    private static String isolat(String sousIdentifiant, Map<String, String> isolats) {
        if (isolats.containsKey(sousIdentifiant)) {
            return sousIdentifiant;
        }
        String parent = sousIdentifiant.split("\\.", -1)[0];
        if (!isolats.containsKey(parent)) {
            throw new OrganismeInconnu();
        }
        return parent;
    }
}
