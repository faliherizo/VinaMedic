package ca.vinaitsolution.vinamedic.decision.domaine.politique;

import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Cible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Molécule sous surveillance prescrite (EF-24) : une molécule visée administrée dans les {@code fenetreJours} derniers jours
 * (aujourd'hui compris). Le contexte ne contient que les molécules sous surveillance le jour de l'évaluation : une molécule
 * retirée de la surveillance n'alerte plus.
 */
public final class PolitiqueMoleculeSurveillee implements PolitiqueDepistage {

    public static final String FENETRE = "fenetreJours";
    public static final String MOTIF = "decision.motif.molecule-surveillee";

    @Override
    public TypeCritere type() {
        return TypeCritere.MOLECULE_SURVEILLEE;
    }

    @Override
    public List<DefinitionParametre> parametresPropres() {
        return List.of(DefinitionParametre.entier(FENETRE, true, 1, 30));
    }

    @Override
    public Optional<Motif> evaluer(ContexteUsager contexte, Parametres parametres) {
        LocalDate debut = contexte.jour().minusDays(parametres.entier(FENETRE) - 1L);
        String molecules = contexte.prisesVisees(Cible.de(parametres)).stream()
                .filter(prise -> !prise.jour().isBefore(debut) && !prise.jour().isAfter(contexte.jour()))
                .map(Prise::molecule).distinct().sorted().collect(Collectors.joining(", "));
        return molecules.isEmpty() ? Optional.empty() : Optional.of(new Motif(MOTIF, Map.of("molecules", molecules)));
    }
}
