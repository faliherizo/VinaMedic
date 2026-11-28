package ca.vinaitsolution.vinamedic.microbiologie.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumulValides;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PeriodeAnalyse;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Valide les filtres d'un antibiogramme cumulé et rapporte toutes les erreurs en une fois, chacune nommant son paramètre (400) :
 * période obligatoire et bornée, au plus {@value #VALEURS_MAXIMUM} valeurs par filtre, codes d'antimicrobien et classes ATC de
 * forme connue.
 */
public final class FiltresCumulValidator {

    public static final int VALEURS_MAXIMUM = 50;
    static final String REQUIS = "commun.validation.requis";
    static final String TROP_DE_VALEURS = "microbiologie.cumul.trop-de-valeurs";
    static final String CLASSE_INVALIDE = "microbiologie.cumul.classe-atc-invalide";
    private static final Pattern CLASSE_ATC = Pattern.compile("[A-Z][0-9A-Z]{0,6}");

    private FiltresCumulValidator() {
    }

    /** @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee au moins un filtre invalide */
    public static CriteresCumulValides valider(CriteresCumul filtres) {
        ErreursValidation erreurs = new ErreursValidation();
        requis(erreurs, "du", filtres.du());
        requis(erreurs, "au", filtres.au());
        Optional<PeriodeAnalyse> periode = filtres.du().isPresent() && filtres.au().isPresent()
                ? erreurs.champ(() -> new PeriodeAnalyse(filtres.du().get(), filtres.au().get())) : Optional.empty();
        borner(erreurs, "installation", filtres.installations());
        borner(erreurs, "unite", filtres.unites());
        borner(erreurs, "typeSpecimen", filtres.typesSpecimen());
        borner(erreurs, "organisme", filtres.organismes());
        borner(erreurs, "antimicrobien", filtres.antimicrobiens());
        borner(erreurs, "classeAtc", filtres.classesAtc());
        Set<CodeAntimicrobien> antimicrobiens = filtres.antimicrobiens().stream()
                .map(code -> erreurs.champ(() -> new CodeAntimicrobien(code))).flatMap(Optional::stream).collect(Collectors.toSet());
        if (filtres.classesAtc().stream().anyMatch(classe -> classe == null || !CLASSE_ATC.matcher(classe).matches())) {
            erreurs.ajouter("classeAtc", CLASSE_INVALIDE);
        }
        erreurs.verifier();
        return new CriteresCumulValides(periode.orElseThrow(), Set.copyOf(filtres.installations()), Set.copyOf(filtres.unites()),
                Set.copyOf(filtres.typesSpecimen()), Set.copyOf(filtres.organismes()), antimicrobiens,
                Set.copyOf(filtres.classesAtc()));
    }

    private static void requis(ErreursValidation erreurs, String champ, Optional<?> valeur) {
        if (valeur.isEmpty()) {
            erreurs.ajouter(champ, REQUIS);
        }
    }

    private static void borner(ErreursValidation erreurs, String champ, List<?> valeurs) {
        if (valeurs.size() > VALEURS_MAXIMUM) {
            erreurs.ajouter(champ, TROP_DE_VALEURS);
        }
    }
}
