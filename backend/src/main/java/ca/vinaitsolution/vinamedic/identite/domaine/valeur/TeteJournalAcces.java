package ca.vinaitsolution.vinamedic.identite.domaine.valeur;

import java.util.Objects;

/**
 * Dernier maillon du journal des accès d'un tenant (EF-34) : rang et empreinte ; la chaîne vide part du rang 0 et d'une empreinte
 * nulle.
 */
public record TeteJournalAcces(long rang, String empreinte) {

    public static final TeteJournalAcces INITIALE = new TeteJournalAcces(0, "0".repeat(64));

    public TeteJournalAcces {
        Objects.requireNonNull(empreinte, "empreinte");
        if (rang < 0) {
            throw new IllegalArgumentException("rang négatif");
        }
    }
}
