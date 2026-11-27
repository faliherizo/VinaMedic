package ca.vinaitsolution.vinamedic.laboratoire.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ParametresIncomplets;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CodesObservation;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ObservationRecue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres du laboratoire propres au tenant (ST-01 bis, règles 1 et 2) : quels catalogues fournissent les types de spécimen
 * et les organismes, quels codes d'observation portent un organisme. Rien n'est nommé par le logiciel.
 */
public final class ParametresLaboratoire {

    private final LocataireId locataire;
    private Designation designation;

    /** Ce que le tenant a désigné ; un catalogue absent n'est pas désigné. */
    public record Designation(Optional<CatalogueRef> specimens, Optional<CatalogueRef> organismes, CodesObservation codes) {

        public Designation {
            Objects.requireNonNull(specimens, "specimens");
            Objects.requireNonNull(organismes, "organismes");
            Objects.requireNonNull(codes, "codes");
        }
    }

    public ParametresLaboratoire(LocataireId locataire, Designation designation) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.designation = Objects.requireNonNull(designation, "designation");
    }

    public static ParametresLaboratoire initiaux(LocataireId locataire) {
        return new ParametresLaboratoire(locataire, new Designation(Optional.empty(), Optional.empty(),
                CodesObservation.aucun()));
    }

    public void designer(Designation nouvelle) {
        designation = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    public CatalogueRef exigerCatalogueSpecimens() {
        return designation.specimens().orElseThrow(ParametresIncomplets::new);
    }

    public CatalogueRef exigerCatalogueOrganismes() {
        return designation.organismes().orElseThrow(ParametresIncomplets::new);
    }

    /** Codes des organismes transmis : valeurs des observations dont le code est un code d'observation d'organisme. */
    public List<String> organismesParmi(List<ObservationRecue> observations) {
        return observations.stream().filter(observation -> designation.codes().contient(observation.code()))
                .map(ObservationRecue::valeur).toList();
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Designation designation() {
        return designation;
    }
}
