package ca.vinaitsolution.vinamedic.identite.domaine.entite;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Maillon du journal des accès (EF-34, VM-21) : son empreinte couvre l'empreinte précédente, son rang et tout le contenu de
 * l'entrée ; toute modification d'un champ, tout maillon retiré ou réordonné rompt la chaîne.
 */
public record MaillonJournalAcces(long rang, Instant horodatage, Contenu contenu, String precedente, String empreinte) {

    /** Ce que l'entrée consigne, tel qu'enregistré : un champ inconnu est vide. */
    public record Contenu(String nature, String sujet, String methode, String origine, String detail) {

        public Contenu {
            Objects.requireNonNull(nature, "nature");
            sujet = Objects.requireNonNullElse(sujet, "");
            methode = Objects.requireNonNullElse(methode, "");
            origine = Objects.requireNonNullElse(origine, "");
            detail = Objects.requireNonNullElse(detail, "");
        }
    }

    /**
     * L'horodatage est ramené à la microseconde, précision de {@code TIMESTAMPTZ} : l'empreinte calculée à l'écriture est
     * identique à celle recalculée sur l'entrée relue.
     */
    public MaillonJournalAcces {
        horodatage = Objects.requireNonNull(horodatage, "horodatage").truncatedTo(ChronoUnit.MICROS);
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(precedente, "precedente");
        Objects.requireNonNull(empreinte, "empreinte");
        if (rang < 1) {
            throw new IllegalArgumentException("le rang commence à 1");
        }
    }

    /** Maillon qui suit la tête : rang + 1, empreinte calculée par la fonction injectée. */
    public static MaillonJournalAcces suivant(TeteJournalAcces tete, Instant horodatage, Contenu contenu, UnaryOperator<String> empreinte) {
        long rang = tete.rang() + 1;
        Instant juste = horodatage.truncatedTo(ChronoUnit.MICROS);
        return new MaillonJournalAcces(rang, juste, contenu, tete.empreinte(), empreinte.apply(texte(tete.empreinte(), rang, juste, contenu)));
    }

    /**
     * Horodatage d'un nouveau maillon, strictement postérieur à celui de la tête : deux instances dont les horloges divergent
     * n'inversent jamais l'ordre des rangs et des horodatages, et la rétention, qui retire les horodatages les plus anciens, retire
     * toujours un préfixe de la chaîne (ADR 0064).
     */
    public static Instant horodatageApres(Optional<Instant> tete, Instant maintenant) {
        Instant juste = maintenant.truncatedTo(ChronoUnit.MICROS);
        return tete.map(precedent -> precedent.plus(1, ChronoUnit.MICROS)).filter(juste::isBefore).orElse(juste);
    }

    /** L'empreinte recalculée égale-t-elle l'empreinte enregistrée ? */
    public boolean estIntegre(UnaryOperator<String> empreinte) {
        return this.empreinte.equals(empreinte.apply(texte(precedente, rang, horodatage, contenu)));
    }

    /** Ce maillon pris comme tête : point de départ du maillon suivant. */
    public TeteJournalAcces commeTete() {
        return new TeteJournalAcces(rang, empreinte);
    }

    /**
     * Texte canonique empreinté : les champs dans un ordre fixe, chacun préfixé de sa longueur — un saut de ligne dans le détail ne
     * peut pas déplacer du contenu d'un champ à l'autre sans changer l'empreinte.
     */
    static String texte(String precedente, long rang, Instant horodatage, Contenu contenu) {
        return Stream.of(precedente, Long.toString(rang), horodatage.toString(), contenu.nature(), contenu.sujet(), contenu.methode(),
                contenu.origine(), contenu.detail()).map(champ -> champ.length() + ":" + champ).collect(Collectors.joining("\n"));
    }
}
