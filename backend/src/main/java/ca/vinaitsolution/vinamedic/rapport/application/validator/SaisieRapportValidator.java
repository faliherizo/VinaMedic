package ca.vinaitsolution.vinamedic.rapport.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeModele;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Saisie neutre d'un rapport (type, filtres, regroupement, période) en valeurs du domaine ; toutes les erreurs en une fois (400). */
public final class SaisieRapportValidator {

    /** Saisie : type, filtres à valeurs multiples, regroupement, période fixe (du, au) ou glissante (jours). */
    public record Saisie(String type, Map<String, List<String>> filtres, Optional<String> regroupement, Optional<LocalDate> du,
                         Optional<LocalDate> au, Optional<Integer> joursGlissants) {
    }

    /** Critères et période d'un modèle validés. */
    public record Validee(CriteresRapport criteres, PeriodeModele periode) {
    }

    private SaisieRapportValidator() {
    }

    public static Validee valider(Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<TypeRapport> type = erreurs.champ(() -> TypeRapport.lire(saisie.type()));
        Optional<FiltresRapport> filtres = erreurs.champ(() -> new FiltresRapport(saisie.filtres() == null ? Map.of()
                : saisie.filtres().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                entree -> entree.getValue() == null ? Set.<String>of() : Set.copyOf(entree.getValue())))));
        Optional<PeriodeModele> periode = erreurs.champ(() -> periode(saisie));
        erreurs.verifier();
        return new Validee(new CriteresRapport(type.orElseThrow(), filtres.orElseThrow(), saisie.regroupement()), periode.orElseThrow());
    }

    private static PeriodeModele periode(Saisie saisie) {
        return saisie.joursGlissants().map(PeriodeModele::glissante)
                .orElseGet(() -> PeriodeModele.fixe(new PeriodeRapport(saisie.du().orElse(null), saisie.au().orElse(null))));
    }
}
