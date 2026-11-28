package ca.vinaitsolution.vinamedic.microbiologie.domaine.service;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CompteInterpretations;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.IsolatCandidat;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Règles CLSI M39 de l'antibiogramme cumulé (VM-14, § 1) appliquées à des candidats déjà filtrés : premier isolat par usager et
 * organisme (R-4), interprétation la moins sensible d'une molécule testée deux fois (R-5), comptes par organisme × molécule. La
 * lecture SQL applique les mêmes règles ; le contrat partagé du port prouve l'égalité.
 */
public final class ReglesCumul {

    /** Départage par la forme textuelle de l'identifiant : l'ordre des octets, celui de PostgreSQL (UUID#compareTo est signé). */
    private static final Comparator<IsolatCandidat> CHRONOLOGIE = Comparator.comparing(IsolatCandidat::preleveLe)
            .thenComparing(candidat -> candidat.antibiogramme().toString());

    private ReglesCumul() {
    }

    /** Organisme et molécule d'une case. */
    public record CleCase(UUID organisme, CodeAntimicrobien antimicrobien) {
    }

    /** R-4 : pour chaque usager × organisme, le candidat prélevé le premier (puis l'identifiant), quel que soit son profil. */
    public static List<IsolatCandidat> premiersIsolats(Collection<IsolatCandidat> candidats) {
        return candidats.stream().collect(Collectors.toMap(candidat -> List.of(candidat.patient(), candidat.organisme()),
                        Function.identity(), (un, autre) -> CHRONOLOGIE.compare(un, autre) <= 0 ? un : autre))
                .values().stream().sorted(CHRONOLOGIE).toList();
    }

    /** R-5 : R l'emporte sur I, I sur S (ordre de déclaration de l'énumération). */
    public static Interpretation interpretationRetenue(Collection<Interpretation> interpretations) {
        return interpretations.stream().max(Comparator.naturalOrder())
                .orElseThrow(() -> new IllegalArgumentException("Aucune interprétation"));
    }

    /** Nombre de premiers isolats par organisme. */
    public static Map<UUID, Integer> isolatsParOrganisme(Collection<IsolatCandidat> premiers) {
        return premiers.stream().collect(Collectors.groupingBy(IsolatCandidat::organisme, LinkedHashMap::new,
                Collectors.summingInt(premier -> 1)));
    }

    /** Comptes S/I/R par organisme × molécule ; chaque premier isolat compte une fois par molécule testée. */
    public static Map<CleCase, CompteInterpretations> compter(Collection<IsolatCandidat> premiers) {
        Map<CleCase, CompteInterpretations> comptes = new LinkedHashMap<>();
        for (IsolatCandidat premier : premiers) {
            premier.lignes().stream().collect(Collectors.groupingBy(IsolatCandidat.Ligne::antimicrobien, LinkedHashMap::new,
                            Collectors.mapping(IsolatCandidat.Ligne::interpretation, Collectors.toList())))
                    .forEach((antimicrobien, interpretations) -> comptes.merge(new CleCase(premier.organisme(), antimicrobien),
                            CompteInterpretations.AUCUN.ajouter(interpretationRetenue(interpretations)),
                            CompteInterpretations::plus));
        }
        return comptes;
    }
}
