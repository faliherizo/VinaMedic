package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;

/**
 * DDD de référence (OMS) d'une voie, en vigueur à partir de {@code effetDu} et jusqu'à la DDD suivante de la même voie (EF-19 :
 * une révision de l'OMS est une nouvelle valeur datée, jamais une réécriture).
 */
public record DddReference(VoieAdministration voie, QuantiteDdd quantite, UniteDose unite, LocalDate effetDu) {

    public DddReference {
        Objects.requireNonNull(voie, "voie");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(unite, "unite");
        effetDu = new DateEffet(effetDu).valeur();
    }

    /** La DDD est-elle déjà entrée en vigueur ce jour-là ? */
    public boolean estApplicableLe(LocalDate jour) {
        return !effetDu.isAfter(jour);
    }

    /** Même voie et même date d'effet : deux DDD ne peuvent pas prétendre à la même échéance. */
    public boolean memeEcheanceQue(DddReference autre) {
        return voie.equals(autre.voie) && effetDu.equals(autre.effetDu);
    }
}
