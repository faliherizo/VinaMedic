package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

import java.util.Objects;

/** Code d'un système source (ST-16 a, ADR 0027) : traduit à la lecture par les correspondances du tenant, jamais à la réception. */
public record CodeSource(String systeme, String code) {

    public CodeSource {
        Objects.requireNonNull(systeme, "systeme");
        Objects.requireNonNull(code, "code");
    }
}
