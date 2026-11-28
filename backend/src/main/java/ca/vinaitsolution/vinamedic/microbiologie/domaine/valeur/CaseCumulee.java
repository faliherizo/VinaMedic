package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Case organisme × antimicrobien d'un antibiogramme cumulé : compte des premiers isolats testés et % S, que l'on ne publie qu'au
 * seuil atteint (R-8 de VM-14) ; sous le seuil, la case reste avec son nombre d'isolats, sans pourcentage.
 */
public record CaseCumulee(UUID organisme, CodeAntimicrobien antimicrobien, CompteInterpretations compte,
                          Optional<PourcentageSensible> pourcentage, boolean estSousSeuil) {

    public CaseCumulee {
        Objects.requireNonNull(organisme, "organisme");
        Objects.requireNonNull(antimicrobien, "antimicrobien");
        Objects.requireNonNull(compte, "compte");
        Objects.requireNonNull(pourcentage, "pourcentage");
        if (estSousSeuil && pourcentage.isPresent()) {
            throw new IllegalArgumentException("Une case sous le seuil ne publie pas de pourcentage");
        }
    }

    public static CaseCumulee calculer(UUID organisme, CodeAntimicrobien antimicrobien, CompteInterpretations compte,
                                       SeuilIsolats seuil) {
        boolean estSousSeuil = seuil.masque(compte.testes());
        return new CaseCumulee(organisme, antimicrobien, compte,
                estSousSeuil ? Optional.empty() : PourcentageSensible.de(compte), estSousSeuil);
    }
}
