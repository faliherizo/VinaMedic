package ca.vinaitsolution.vinamedic.suivi.domaine.service;

import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.EcartTolere;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FenetreJours;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.JourAdministre;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PeriodeAntibiotique;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Règle de continuité d'un antibiotique (VM-08, CA-2) : par molécule × voie, deux jours administrés successifs appartiennent à la
 * même période si au plus {@link EcartTolere} jours sans administration les séparent ; au-delà, l'antibiotique est interrompu puis
 * repris. Les périodes hors de la fenêtre sont écartées ; celles qui la débordent sont bornées et marquées. Les jours lus hors de
 * la fenêtre (marge) ne servent qu'à décider de la continuité.
 */
public final class ContinuiteAdministrations {

    private final EcartTolere ecart;

    public ContinuiteAdministrations(EcartTolere ecart) {
        this.ecart = Objects.requireNonNull(ecart, "ecart");
    }

    public EcartTolere ecart() {
        return ecart;
    }

    /** Périodes de la fenêtre, triées par premier jour puis par molécule et voie. */
    public List<PeriodeAntibiotique> periodes(List<JourAdministre> lus, FenetreJours fenetre) {
        Map<JourAdministre.Traitement, List<JourAdministre>> parTraitement = new LinkedHashMap<>();
        lus.stream().sorted(Comparator.comparing(JourAdministre::jour))
                .forEach(jour -> parTraitement.computeIfAbsent(jour.traitement(), cle -> new ArrayList<>()).add(jour));
        return parTraitement.values().stream().flatMap(jours -> regrouper(jours).stream())
                .filter(groupe -> chevauche(groupe, fenetre)).map(groupe -> borner(groupe, fenetre))
                .sorted(Comparator.comparing(PeriodeAntibiotique::debut)
                        .thenComparing(periode -> periode.traitement().code())
                        .thenComparing(periode -> periode.traitement().voie()))
                .toList();
    }

    /** Jours triés d'un même traitement, coupés là où l'écart dépasse le tolérable. */
    private List<List<JourAdministre>> regrouper(List<JourAdministre> jours) {
        List<List<JourAdministre>> groupes = new ArrayList<>();
        List<JourAdministre> courant = new ArrayList<>();
        for (JourAdministre jour : jours) {
            if (!courant.isEmpty() && joursSansAdministration(courant.getLast().jour(), jour.jour()) > ecart.jours()) {
                groupes.add(courant);
                courant = new ArrayList<>();
            }
            courant.add(jour);
        }
        groupes.add(courant);
        return groupes;
    }

    private static long joursSansAdministration(LocalDate precedent, LocalDate suivant) {
        return Math.max(0, ChronoUnit.DAYS.between(precedent, suivant) - 1);
    }

    private static boolean chevauche(List<JourAdministre> groupe, FenetreJours fenetre) {
        return !groupe.getFirst().jour().isAfter(fenetre.au()) && !groupe.getLast().jour().isBefore(fenetre.du());
    }

    private static PeriodeAntibiotique borner(List<JourAdministre> groupe, FenetreJours fenetre) {
        LocalDate premier = groupe.getFirst().jour();
        LocalDate dernier = groupe.getLast().jour();
        List<JourAdministre> visibles = groupe.stream().filter(jour -> fenetre.contient(jour.jour())).toList();
        return new PeriodeAntibiotique(groupe.getFirst().traitement(), premier.isBefore(fenetre.du()) ? fenetre.du() : premier,
                dernier.isAfter(fenetre.au()) ? fenetre.au() : dernier,
                new PeriodeAntibiotique.Debordement(premier.isBefore(fenetre.du()), dernier.isAfter(fenetre.au())), visibles);
    }
}
