package ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.LireOptionsCumulRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.OptionsCumulVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Valeurs proposées aux filtres (VM-14) : structure du tenant, valeurs en vigueur des catalogues désignés (spécimens et organismes
 * du laboratoire, antibiotiques de l'antibiogramme), antimicrobiens résolus au référentiel (VM-01) et leurs classes ATC. Chaque
 * liste est un référentiel borné (catalogues, installations et unités du tenant).
 */
public class LireOptionsCumulGestionnaire {

    static final String ROLE_ANTIBIOTIQUES = "microbiologie.antibiotiques";

    private final RepertoireInstallations structure;
    private final CataloguesLaboratoire laboratoire;
    private final DesignationsCatalogues designations;
    private final LibellesAntibiogrammeGestionnaire libelles;

    public LireOptionsCumulGestionnaire(RepertoireInstallations structure, CataloguesLaboratoire laboratoire,
                                        DesignationsCatalogues designations, LibellesAntibiogrammeGestionnaire libelles) {
        this.structure = structure;
        this.laboratoire = laboratoire;
        this.designations = designations;
        this.libelles = libelles;
    }

    @ReferentielBorne
    public OptionsCumulVue traiter(LireOptionsCumulRequete requete) {
        LocataireId locataire = requete.locataire();
        List<String> codes = libelles.valeursEnVigueur(locataire, designations.designe(locataire, ROLE_ANTIBIOTIQUES)
                .map(Object::toString)).stream().map(ValeurCatalogueVue::code).toList();
        List<AntimicrobienPublieVue> antimicrobiens = libelles.antimicrobiens(locataire, codes).values().stream()
                .sorted(Comparator.comparing(AntimicrobienPublieVue::code)).toList();
        return new OptionsCumulVue(structure.installations(locataire), structure.unites(locataire),
                libelles.valeursEnVigueur(locataire, laboratoire.catalogueSpecimens(locataire)),
                libelles.valeursEnVigueur(locataire, laboratoire.catalogueOrganismes(locataire)), antimicrobiens,
                antimicrobiens.stream().map(AntimicrobienPublieVue::classeAtc).filter(Objects::nonNull).distinct().sorted().toList());
    }
}
