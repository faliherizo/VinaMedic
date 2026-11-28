package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.Objects;

/** Constat d'une version de règle sur un usager : ce qu'une alerte porte, à sa création comme à chaque actualisation. */
public record Emission(int versionRegle, TypeCritere strategie, PrioriteAlerte priorite, Motif motif, TexteBilingue suggestion) {

    public Emission {
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(priorite, "priorite");
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(suggestion, "suggestion");
    }

    public NatureAlerte nature() {
        return strategie.nature();
    }
}
