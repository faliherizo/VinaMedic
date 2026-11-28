package ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.LireOptionsCumulRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.OptionsCumulVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Valeurs proposées aux filtres (VM-14) : structure du tenant, valeurs en vigueur des catalogues désignés (spécimens et organismes
 * du laboratoire, antibiotiques de l'antibiogramme), antimicrobiens résolus au référentiel (VM-01) et leurs classes ATC.
 */
public class LireOptionsCumulGestionnaire {

    static final String ROLE_ANTIBIOTIQUES = "microbiologie.antibiotiques";

    private final RepertoireInstallations structure;
    private final CataloguesLaboratoire laboratoire;
    private final Catalogues catalogues;
    private final LibellesAntibiogrammeGestionnaire libelles;

    /** Catalogues du référentiel : valeurs et désignations. */
    public record Catalogues(ValeursCatalogue valeurs, DesignationsCatalogues designations) {
    }

    public LireOptionsCumulGestionnaire(RepertoireInstallations structure, CataloguesLaboratoire laboratoire, Catalogues catalogues,
                                        LibellesAntibiogrammeGestionnaire libelles) {
        this.structure = structure;
        this.laboratoire = laboratoire;
        this.catalogues = catalogues;
        this.libelles = libelles;
    }

    public OptionsCumulVue traiter(LireOptionsCumulRequete requete) {
        LocataireId locataire = requete.locataire();
        List<AntimicrobienPublieVue> antimicrobiens = libelles.antimicrobiens(locataire,
                        enVigueur(locataire, catalogues.designations().designe(locataire, ROLE_ANTIBIOTIQUES).map(Object::toString))
                                .stream().map(ValeurCatalogueVue::code).toList())
                .values().stream().sorted(Comparator.comparing(AntimicrobienPublieVue::code)).toList();
        return new OptionsCumulVue(structure.installations(locataire), structure.unites(locataire),
                enVigueur(locataire, laboratoire.catalogueSpecimens(locataire)),
                enVigueur(locataire, laboratoire.catalogueOrganismes(locataire)), antimicrobiens,
                antimicrobiens.stream().map(AntimicrobienPublieVue::classeAtc).filter(Objects::nonNull).distinct().sorted().toList());
    }

    private List<ValeurCatalogueVue> enVigueur(LocataireId locataire, Optional<String> catalogue) {
        return catalogue.map(identifiant -> catalogues.valeurs().valeurs(locataire, identifiant)).orElse(List.of()).stream()
                .filter(ValeurCatalogueVue::estEnVigueur).toList();
    }
}
