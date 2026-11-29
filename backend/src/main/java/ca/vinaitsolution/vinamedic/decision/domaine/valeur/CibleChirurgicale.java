package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Chirurgies visées par une règle d'antibioprophylaxie (VM-11), paramètres communs aux trois stratégies : types de chirurgie
 * (codes du catalogue du tenant, facultatif : tous si absent) et fenêtre en jours (l'incision date d'au plus ce nombre de jours).
 */
public record CibleChirurgicale(List<String> typesChirurgie, int fenetreJours) {

    public static final String TYPES = "typesChirurgie";
    public static final String FENETRE = "fenetreJours";
    public static final int FENETRE_MAXIMALE = 30;
    public static final List<DefinitionParametre> DEFINITIONS = List.of(DefinitionParametre.codes(TYPES, false),
            DefinitionParametre.entier(FENETRE, true, 1, FENETRE_MAXIMALE));

    public CibleChirurgicale {
        typesChirurgie = List.copyOf(typesChirurgie);
    }

    public static CibleChirurgicale de(Parametres parametres) {
        return new CibleChirurgicale(parametres.codes(TYPES), parametres.entier(FENETRE));
    }

    public boolean vise(ActeChirurgical acte) {
        return typesChirurgie.isEmpty() || typesChirurgie.contains(acte.typeChirurgie());
    }

    /** Chirurgies visées dont l'incision tombe dans la fenêtre qui finit le jour donné, la plus récente d'abord. */
    public List<ActeChirurgical> jugees(List<ActeChirurgical> actes, LocalDate jour) {
        LocalDate debut = jour.minusDays(fenetreJours);
        return actes.stream().filter(this::vise)
                .filter(acte -> !acte.incisionLe().toLocalDate().isBefore(debut) && !acte.incisionLe().toLocalDate().isAfter(jour))
                .sorted(Comparator.comparing(ActeChirurgical::incisionLe).reversed()).toList();
    }
}
