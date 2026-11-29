package ca.vinaitsolution.vinamedic.suivi.domaine.service;

import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.OrigineMembre;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Membres d'une liste de travail (EF-09, ADR 0053) : les usagers de la portée, plus les usagers ajoutés, moins les usagers retirés.
 * Un usager de la portée garde son entrée (annotation) ; un usager ajouté qui est aussi dans la portée n'y figure qu'une fois, au titre
 * de la portée. Ordre : la portée dans l'ordre reçu, puis les ajouts dans l'ordre des entrées.
 */
public final class CompositionListe {

    private CompositionListe() {
    }

    public static List<Membre> composer(Collection<UsagerRef> portee, Collection<EntreeListe> entrees) {
        Map<UsagerRef, EntreeListe> parUsager = new LinkedHashMap<>();
        entrees.forEach(entree -> parUsager.putIfAbsent(entree.usager(), entree));
        Set<UsagerRef> dansLaPortee = new LinkedHashSet<>(portee);
        List<Membre> membres = new ArrayList<>();
        for (UsagerRef usager : dansLaPortee) {
            Optional<EntreeListe> entree = Optional.ofNullable(parUsager.get(usager));
            if (entree.filter(EntreeListe::estRetiree).isEmpty()) {
                membres.add(new Membre(usager, OrigineMembre.PORTEE, entree));
            }
        }
        parUsager.values().stream().filter(entree -> !entree.estRetiree() && !dansLaPortee.contains(entree.usager()))
                .forEach(entree -> membres.add(new Membre(entree.usager(), OrigineMembre.AJOUTE, Optional.of(entree))));
        return List.copyOf(membres);
    }

    /** Usager membre d'une liste, son origine et, s'il en a une, son entrée (annotation, version). */
    public record Membre(UsagerRef usager, OrigineMembre origine, Optional<EntreeListe> entree) {

        public Membre {
            Objects.requireNonNull(usager, "usager");
            Objects.requireNonNull(origine, "origine");
            Objects.requireNonNull(entree, "entree");
        }
    }
}
