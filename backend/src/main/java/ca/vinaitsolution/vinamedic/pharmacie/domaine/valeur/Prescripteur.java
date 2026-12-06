package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;

/**
 * Médecin prescripteur transmis avec la dose (VM-18, EF-04, EF-07) : identifiant chez la source (ORC-12.1, numéro de permis ou de
 * pratique) et nom affichable (ORC-12.2, ORC-12.3), tels que reçus. Professionnel, jamais un renseignement de l'usager.
 */
public record Prescripteur(String identifiant, Optional<String> nom) {

    public static final String INVALIDE = "pharmacie.administration.prescripteur-invalide";
    static final int IDENTIFIANT = 60;
    static final int NOM = 120;

    public Prescripteur {
        Objects.requireNonNull(identifiant, "identifiant");
        Objects.requireNonNull(nom, "nom");
        if (!OrigineAdministration.estTexteSource(identifiant, IDENTIFIANT)
                || nom.filter(texte -> !OrigineAdministration.estTexteSource(texte, NOM)).isPresent()) {
            throw ValidationEchouee.surLeChamp("prescripteur", INVALIDE);
        }
    }
}
