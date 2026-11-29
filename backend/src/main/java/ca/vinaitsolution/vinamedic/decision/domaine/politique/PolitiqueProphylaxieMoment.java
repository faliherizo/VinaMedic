package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.service.DosesProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Jugement;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Moment de l'antibioprophylaxie (EF-28 : avant l'incision) : la première dose d'induction est administrée au plus
 * {@code minutesAvantMax} minutes avant l'incision, et pas après. Plus tôt : précoce ; après l'incision : tardive ; aucune dose
 * avant la fin de la chirurgie : absente, jugée seulement à partir du lendemain de la fin.
 */
public final class PolitiqueProphylaxieMoment extends PolitiqueProphylaxie {

    public static final String MINUTES_AVANT_MAX = "minutesAvantMax";
    public static final String PRECOCE = "decision.motif.prophylaxie-precoce";
    public static final String TARDIVE = "decision.motif.prophylaxie-tardive";
    public static final String ABSENTE = "decision.motif.prophylaxie-absente";
    public static final String MINUTES = "minutes";

    @Override
    public TypeCritere type() {
        return TypeCritere.PROPHYLAXIE_MOMENT;
    }

    @Override
    protected List<DefinitionParametre> parametresDuCritere() {
        return List.of(DefinitionParametre.entier(MINUTES_AVANT_MAX, true, 1, 240));
    }

    @Override
    protected Jugement jugerDoses(ActeChirurgical acte, DosesProphylaxie.Doses doses, Parametres parametres,
                                  LocalDate jour) {
        if (doses.induction().isEmpty()) {
            return absente(acte, jour);
        }
        Prise premiere = doses.induction().getFirst();
        if (premiere.administreeLe().isAfter(acte.incisionLe())) {
            long apres = Duration.between(acte.incisionLe(), premiere.administreeLe()).toMinutes();
            return Jugement.nonConforme(motif(TARDIVE, acte, arguments(premiere, apres)));
        }
        int seuil = parametres.entier(MINUTES_AVANT_MAX);
        long avant = Duration.between(premiere.administreeLe(), acte.incisionLe()).toMinutes();
        if (avant <= seuil) {
            return Jugement.CONFORME;
        }
        Map<String, String> arguments = new HashMap<>(arguments(premiere, avant));
        arguments.put(SEUIL, String.valueOf(seuil));
        return Jugement.nonConforme(motif(PRECOCE, acte, arguments));
    }

    /**
     * Les administrations arrivent en différé : l'absence ne se juge qu'à partir du lendemain de la fin de la chirurgie (le passage
     * quotidien rejuge l'usager) ; avant, la chirurgie est sans objet pour ce critère.
     */
    private static Jugement absente(ActeChirurgical acte, LocalDate jour) {
        if (!jour.isAfter(acte.finLe().toLocalDate())) {
            return Jugement.SANS_OBJET;
        }
        return Jugement.nonConforme(motif(ABSENTE, acte, Map.of()));
    }

    private static Map<String, String> arguments(Prise prise, long minutes) {
        return Map.of(MOLECULE, prise.molecule(), MINUTES, String.valueOf(minutes));
    }
}
