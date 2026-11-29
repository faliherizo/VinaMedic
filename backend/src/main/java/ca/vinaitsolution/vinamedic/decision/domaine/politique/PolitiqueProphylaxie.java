package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.service.DosesProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Cible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CibleChirurgicale;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Jugement;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Stratégie d'antibioprophylaxie chirurgicale (EF-28, VM-11) : elle juge <em>chaque</em> chirurgie (conforme, non conforme, sans
 * objet), ce qui sert aussi à la conformité d'une période ; le dépistage rend le motif de la chirurgie jugée la plus récente non
 * conforme. Paramètres communs : types de chirurgie et fenêtre ({@link CibleChirurgicale}), plus la cible commune de VM-10.
 */
public abstract class PolitiqueProphylaxie implements PolitiqueDepistage {

    public static final String TYPE_CHIRURGIE = "typeChirurgie";
    public static final String INCISION = "incision";
    public static final String MOLECULE = "molecule";
    public static final String SEUIL = "seuil";
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm");

    /** Paramètres propres à ce critère (choix, moment, durée). */
    protected abstract List<DefinitionParametre> parametresDuCritere();

    /** Jugement d'une chirurgie visée sur ses doses (prises ciblées seulement), le jour de l'évaluation. */
    protected abstract Jugement jugerDoses(ActeChirurgical acte, DosesProphylaxie.Doses doses, Parametres parametres,
                                           LocalDate jour);

    @Override
    public final List<DefinitionParametre> parametresPropres() {
        return Stream.concat(CibleChirurgicale.DEFINITIONS.stream(), parametresDuCritere().stream()).toList();
    }

    @Override
    public final Optional<Motif> evaluer(ContexteUsager contexte, Parametres parametres) {
        return CibleChirurgicale.de(parametres).jugees(contexte.actes(), contexte.jour()).stream()
                .map(acte -> juger(contexte, acte, parametres)).flatMap(jugement -> jugement.motif().stream()).findFirst();
    }

    /** Une chirurgie d'un type non visé par la règle est sans objet pour elle. */
    public final Jugement juger(ContexteUsager contexte, ActeChirurgical acte, Parametres parametres) {
        if (!CibleChirurgicale.de(parametres).vise(acte)) {
            return Jugement.SANS_OBJET;
        }
        return jugerDoses(acte, DosesProphylaxie.de(acte, contexte.actes(), contexte.prisesVisees(Cible.de(parametres))),
                parametres, contexte.jour());
    }

    /** Motif nommant la chirurgie (type, heure d'incision locale {@code AAAA-MM-JJTHH:MM}) et ses arguments propres. */
    protected static Motif motif(String code, ActeChirurgical acte, Map<String, String> arguments) {
        Map<String, String> tous = new HashMap<>(arguments);
        tous.put(TYPE_CHIRURGIE, acte.typeChirurgie());
        tous.put(INCISION, HEURE.format(acte.incisionLe()));
        return new Motif(code, tous);
    }

    protected static Map<String, String> molecule(Prise prise) {
        return Map.of(MOLECULE, prise.molecule());
    }
}
