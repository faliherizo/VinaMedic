package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Cible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Avertissement de prescription hors paramètres (EF-29) : une prise courante d'une molécule visée, dans l'{@code unite} (et la
 * {@code voie} si elle est fixée), au-dessus de {@code doseMax} ou au-dessous de {@code doseMin}. Le motif nomme le paramètre
 * franchi, la molécule, la dose administrée et le seuil.
 */
public final class PolitiquePrescriptionHorsParametres implements PolitiqueDepistage {

    public static final String UNITE = "unite";
    public static final String DOSE_MAX = "doseMax";
    public static final String DOSE_MIN = "doseMin";
    public static final String VOIE = "voie";
    public static final String MOTIF = "decision.motif.prescription-hors-parametres";
    public static final String DOSE_ATTENDUE = "decision.parametre.dose-attendue";

    @Override
    public TypeCritere type() {
        return TypeCritere.PRESCRIPTION_HORS_PARAMETRES;
    }

    @Override
    public List<DefinitionParametre> parametresPropres() {
        return List.of(DefinitionParametre.code(UNITE, true), DefinitionParametre.decimal(DOSE_MAX, false),
                DefinitionParametre.decimal(DOSE_MIN, false), DefinitionParametre.code(VOIE, false));
    }

    @Override
    public List<ErreurChamp> verifierEnsemble(Parametres parametres) {
        Optional<BigDecimal> maximum = parametres.decimal(DOSE_MAX);
        Optional<BigDecimal> minimum = parametres.decimal(DOSE_MIN);
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (maximum.isEmpty() && minimum.isEmpty()) {
            erreurs.add(new ErreurChamp("parametres." + DOSE_MAX, DOSE_ATTENDUE));
        }
        if (maximum.isPresent() && minimum.isPresent() && minimum.get().compareTo(maximum.get()) > 0) {
            erreurs.add(new ErreurChamp("parametres." + DOSE_MIN, DefinitionParametre.HORS_BORNES));
        }
        return erreurs;
    }

    @Override
    public Optional<Motif> evaluer(ContexteUsager contexte, Parametres parametres) {
        String unite = parametres.valeur(UNITE).orElseThrow();
        Optional<String> voie = parametres.valeur(VOIE);
        Optional<BigDecimal> maximum = parametres.decimal(DOSE_MAX);
        Optional<BigDecimal> minimum = parametres.decimal(DOSE_MIN);
        return contexte.prisesVisees(Cible.de(parametres)).stream().filter(contexte::estCourante)
                .filter(prise -> prise.unite().equals(unite) && voie.map(prise.voie()::equals).orElse(true))
                .sorted(Comparator.comparing(Prise::jour).reversed().thenComparing(Prise::molecule))
                .flatMap(prise -> depassement(prise, DOSE_MAX, maximum, 1)
                        .or(() -> depassement(prise, DOSE_MIN, minimum, -1)).stream())
                .findFirst();
    }

    /** Motif si la quantité franchit ce seuil dans ce sens (1 : au-dessus, -1 : au-dessous). */
    private static Optional<Motif> depassement(Prise prise, String parametre, Optional<BigDecimal> seuil, int sens) {
        return seuil.filter(valeur -> prise.quantite().compareTo(valeur) == sens)
                .map(valeur -> new Motif(MOTIF, Map.of("parametre", parametre, "molecule", prise.molecule(),
                        "dose", prise.quantite().stripTrailingZeros().toPlainString(),
                        "seuil", valeur.stripTrailingZeros().toPlainString(), "unite", prise.unite())));
    }
}
