package ca.vinaitsolution.vinamedic.microbiologie.domaine.service;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.OrganismeInconnu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.IsolatClasse;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ObservationSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reconnaît les isolats et leurs sensibilités dans les OBX d'un groupe OBR (contrat HL7 de VM-05, §3). Isolat : OBX dont le code
 * est un code d'observation d'organisme du tenant, numéroté par OBX-4 ({@code 1} par défaut). Sensibilité : OBX d'un autre code,
 * avec OBX-4 et OBX-8 renseignés, dans un groupe qui porte au moins un isolat ; son isolat est OBX-4, ou sa partie avant le premier
 * point ({@code 1.2} → {@code 1}). Une numération ou une coloration (sans OBX-8) n'est pas une sensibilité.
 */
public final class ClassementObservations {

    private ClassementObservations() {
    }

    /** Isolats qui portent au moins une sensibilité, dans l'ordre du message ; vide si le groupe n'a pas d'antibiogramme. */
    public static List<IsolatClasse> classer(List<ObservationSource> observations, Collection<String> codesOrganisme) {
        Map<String, String> isolats = new LinkedHashMap<>();
        observations.stream().filter(observation -> estOrganisme(observation, codesOrganisme))
                .forEach(observation -> isolats.putIfAbsent(numero(observation.sousIdentifiant()), observation.valeur()));
        Map<String, List<ObservationSource>> sensibilites = new LinkedHashMap<>();
        observations.stream().filter(observation -> !isolats.isEmpty() && estSensibilite(observation, codesOrganisme))
                .forEach(observation -> sensibilites.computeIfAbsent(isolat(observation.sousIdentifiant(), isolats),
                        cle -> new ArrayList<>()).add(observation));
        return sensibilites.entrySet().stream().map(entree -> new IsolatClasse(new NumeroIsolat(entree.getKey()),
                isolats.get(entree.getKey()), entree.getValue())).toList();
    }

    private static boolean estOrganisme(ObservationSource observation, Collection<String> codesOrganisme) {
        return codesOrganisme.contains(observation.code()) && !observation.valeur().isEmpty();
    }

    private static boolean estSensibilite(ObservationSource observation, Collection<String> codesOrganisme) {
        return !codesOrganisme.contains(observation.code()) && !observation.sousIdentifiant().isEmpty()
                && !observation.interpretation().isEmpty();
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
