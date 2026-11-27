package ca.vinaitsolution.vinamedic.pharmacie.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;

import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de la pharmacie propres au tenant (VM-01, ADR 0041) : quels catalogues du référentiel fournissent les voies
 * d'administration et les unités de dose. Rien n'est nommé par le logiciel ; tant qu'un catalogue n'est pas désigné, aucune DDD
 * ne peut être définie.
 */
public final class ParametresPharmacie {

    private final LocataireId locataire;
    private Designation designation;

    /** Ce que le tenant a désigné ; un catalogue absent n'est pas désigné. */
    public record Designation(Optional<CatalogueRef> voies, Optional<CatalogueRef> unites) {

        public static final Designation AUCUNE = new Designation(Optional.empty(), Optional.empty());

        public Designation {
            Objects.requireNonNull(voies, "voies");
            Objects.requireNonNull(unites, "unites");
        }
    }

    public ParametresPharmacie(LocataireId locataire, Designation designation) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.designation = Objects.requireNonNull(designation, "designation");
    }

    public static ParametresPharmacie initiaux(LocataireId locataire) {
        return new ParametresPharmacie(locataire, Designation.AUCUNE);
    }

    public void designer(Designation nouvelle) {
        designation = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Designation designation() {
        return designation;
    }
}
