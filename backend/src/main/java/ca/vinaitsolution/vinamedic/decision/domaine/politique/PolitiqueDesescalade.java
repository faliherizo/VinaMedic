package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Cible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ResultatAntibiogramme;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Désescalade possible au vu de l'antibiogramme : une molécule visée (spectre large) est courante et le plus récent antibiogramme
 * définitif (FINAL ou CORRIGE), prélevé dans les {@code fenetreJours} derniers jours, montre une {@code alternatives} sensible
 * (S). La première alternative sensible, dans l'ordre saisi, est suggérée.
 */
public final class PolitiqueDesescalade implements PolitiqueDepistage {

    public static final String ALTERNATIVES = "alternatives";
    public static final String FENETRE = "fenetreJours";
    public static final String MOTIF = "decision.motif.desescalade-possible";

    @Override
    public TypeCritere type() {
        return TypeCritere.DESESCALADE_POSSIBLE;
    }

    @Override
    public List<DefinitionParametre> parametresPropres() {
        return List.of(DefinitionParametre.molecules(ALTERNATIVES, true), DefinitionParametre.entier(FENETRE, true, 1, 30));
    }

    @Override
    public Optional<Motif> evaluer(ContexteUsager contexte, Parametres parametres) {
        List<String> alternatives = parametres.codes(ALTERNATIVES);
        Optional<String> large = contexte.prisesVisees(Cible.de(parametres)).stream().filter(contexte::estCourante)
                .map(Prise::molecule).filter(molecule -> !alternatives.contains(molecule)).sorted().findFirst();
        LocalDateTime debut = contexte.jour().minusDays(parametres.entier(FENETRE)).atStartOfDay();
        Optional<ResultatAntibiogramme> recent = contexte.antibiogrammes().stream().filter(ResultatAntibiogramme::estDefinitif)
                .filter(antibiogramme -> !antibiogramme.preleveLe().isBefore(debut))
                .max(Comparator.comparing(ResultatAntibiogramme::preleveLe));
        return large.flatMap(molecule -> recent.flatMap(antibiogramme -> alternatives.stream()
                .filter(antibiogramme::estSensibleA).findFirst()
                .map(alternative -> new Motif(MOTIF, Map.of("molecule", molecule, "alternative", alternative)))));
    }
}
