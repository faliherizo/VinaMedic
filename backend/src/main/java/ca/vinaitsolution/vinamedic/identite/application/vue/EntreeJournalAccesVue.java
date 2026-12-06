package ca.vinaitsolution.vinamedic.identite.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Entrée du journal des accès ; sujet, méthode et origine vides s'ils sont inconnus ; chaînage absent pour une entrée antérieure
 * à la chaîne (VM-21).
 */
public record EntreeJournalAccesVue(Instant horodatage, Contenu contenu, Optional<Chainage> chainage) {

    /** Ce que l'entrée consigne. */
    public record Contenu(String nature, String sujet, String methode, String origine, String detail) {
    }

    /** Rang dans la chaîne du tenant, empreinte du maillon précédent et empreinte de l'entrée. */
    public record Chainage(long rang, String precedente, String empreinte) {
    }

    public EntreeJournalAccesVue {
        Objects.requireNonNull(horodatage, "horodatage");
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(chainage, "chainage");
    }
}
