package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Version d'une règle (ajout seul, ADR 0041) : son contenu ne change jamais ; seul son statut passe, une fois, du brouillon à
 * approuvée ou refusée, par la décision d'une personne ({@code decision}) et, pour un refus, son motif.
 */
public record VersionRegle(int numero, ContenuRegle contenu, Signature redaction, StatutVersion statut,
                           Optional<Signature> decision, Optional<String> motifRefus) {

    public VersionRegle {
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(redaction, "redaction");
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(motifRefus, "motifRefus");
    }

    public static VersionRegle brouillon(int numero, ContenuRegle contenu, Signature redaction) {
        return new VersionRegle(numero, contenu, redaction, StatutVersion.BROUILLON, Optional.empty(), Optional.empty());
    }

    public boolean estBrouillon() {
        return statut == StatutVersion.BROUILLON;
    }

    /** Approuvée et d'effet au plus tard ce jour-là : candidate à la vigueur (la plus récente l'emporte). */
    public boolean estApplicableLe(LocalDate jour) {
        return statut == StatutVersion.APPROUVEE && !contenu.effetDu().isAfter(jour);
    }

    VersionRegle decidee(StatutVersion nouveau, Signature signature, Optional<String> motif) {
        return new VersionRegle(numero, contenu, redaction, nouveau, Optional.of(signature), motif);
    }

    public VersionRegle approuvee(Signature approbation) {
        return decidee(StatutVersion.APPROUVEE, approbation, Optional.empty());
    }

    public VersionRegle refusee(Signature refus, String motif) {
        return decidee(StatutVersion.REFUSEE, refus, Optional.of(motif));
    }
}
