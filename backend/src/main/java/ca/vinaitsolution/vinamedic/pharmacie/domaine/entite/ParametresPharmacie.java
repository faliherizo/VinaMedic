package ca.vinaitsolution.vinamedic.pharmacie.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de la pharmacie propres au tenant (VM-01, ADR 0041) : quels catalogues du référentiel fournissent les voies
 * d'administration et les unités de dose. Rien n'est nommé par le logiciel ; tant qu'un catalogue n'est pas désigné, aucune DDD
 * ne peut être définie. Une désignation se fait sur la version lue (ADR 0040).
 */
public final class ParametresPharmacie {

    /** Révision de paramètres jamais enregistrés : version initiale, sans auteur. */
    static final Revision JAMAIS_ENREGISTRES = new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH);

    private final LocataireId locataire;
    private Designation designation;
    private Revision revision;

    /** Ce que le tenant a désigné ; un catalogue absent n'est pas désigné. */
    public record Designation(Optional<CatalogueRef> voies, Optional<CatalogueRef> unites) {

        public static final Designation AUCUNE = new Designation(Optional.empty(), Optional.empty());

        public Designation {
            Objects.requireNonNull(voies, "voies");
            Objects.requireNonNull(unites, "unites");
        }
    }

    public ParametresPharmacie(LocataireId locataire, Designation designation, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.designation = Objects.requireNonNull(designation, "designation");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ParametresPharmacie initiaux(LocataireId locataire) {
        return new ParametresPharmacie(locataire, Designation.AUCUNE, JAMAIS_ENREGISTRES);
    }

    /** Nouvelle désignation, sur la version lue seulement. */
    public void designer(Designation nouvelle, Modification modification) {
        Objects.requireNonNull(nouvelle, "nouvelle");
        revision = revision.succeder(modification);
        designation = nouvelle;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Designation designation() {
        return designation;
    }

    public Revision revision() {
        return revision;
    }
}
