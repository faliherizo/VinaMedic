package ca.vinaitsolution.vinamedic.patient.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.requete.LireParametresPatientRequete;
import ca.vinaitsolution.vinamedic.patient.application.validator.SexeValidator;
import ca.vinaitsolution.vinamedic.patient.application.vue.ParametresPatientVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Catalogue des sexes désigné dans le référentiel et ses valeurs, proposées à la saisie d'un patient (référentiels bornés). */
public class LireParametresPatientGestionnaire {

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;

    public LireParametresPatientGestionnaire(DesignationsCatalogues designations, ValeursCatalogue catalogues) {
        this.designations = designations;
        this.catalogues = catalogues;
    }

    @ReferentielBorne
    public ParametresPatientVue traiter(LireParametresPatientRequete requete) {
        LocataireId locataire = requete.locataire();
        Optional<UUID> designe = designations.designe(locataire, SexeValidator.ROLE_SEXE);
        return new ParametresPatientVue(designe, catalogues.catalogues(locataire),
                designe.map(catalogue -> catalogues.valeurs(locataire, catalogue.toString())).orElse(List.of()));
    }
}
