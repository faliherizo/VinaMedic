package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Libellés en vigueur de la ligne du temps (EF-02) : catalogues que le tenant a désignés pour les spécimens, les organismes
 * (laboratoire) et les analyses suivies (rôle {@value ResultatsPatient#ROLE_ANALYSES_SUIVIES}), chacun lu une fois et borné à
 * 200 valeurs ; un antimicrobien lu une fois par code distinct. Un catalogue non désigné n'a pas de libellé.
 */
public class LibellesLigneTempsGestionnaire {

    private final CataloguesLaboratoire laboratoire;
    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;
    private final ReferentielAntimicrobiens antimicrobiens;

    public LibellesLigneTempsGestionnaire(CataloguesLaboratoire laboratoire, DesignationsCatalogues designations,
                                          ValeursCatalogue catalogues, ReferentielAntimicrobiens antimicrobiens) {
        this.laboratoire = laboratoire;
        this.designations = designations;
        this.catalogues = catalogues;
        this.antimicrobiens = antimicrobiens;
    }

    Map<UUID, ValeurCatalogueVue> specimens(LocataireId locataire) {
        return parId(valeurs(locataire, laboratoire.catalogueSpecimens(locataire)));
    }

    Map<UUID, ValeurCatalogueVue> organismes(LocataireId locataire) {
        return parId(valeurs(locataire, laboratoire.catalogueOrganismes(locataire)));
    }

    /** Analyses suivies dans l'ordre du catalogue (ordre, puis code). */
    List<ValeurCatalogueVue> analyses(LocataireId locataire) {
        return valeurs(locataire, designations.designe(locataire, ResultatsPatient.ROLE_ANALYSES_SUIVIES).map(UUID::toString))
                .stream().sorted(Comparator.comparingInt(ValeurCatalogueVue::ordre).thenComparing(ValeurCatalogueVue::code))
                .toList();
    }

    Map<String, AntimicrobienPublieVue> antimicrobiens(LocataireId locataire, Collection<String> codes) {
        return codes.stream().distinct().map(code -> antimicrobiens.parCode(locataire, code)).flatMap(Optional::stream)
                .collect(Collectors.toMap(AntimicrobienPublieVue::code, Function.identity(), (premier, autre) -> premier));
    }

    private List<ValeurCatalogueVue> valeurs(LocataireId locataire, Optional<String> catalogue) {
        return catalogue.map(id -> catalogues.valeurs(locataire, id)).orElse(List.of());
    }

    private static Map<UUID, ValeurCatalogueVue> parId(List<ValeurCatalogueVue> valeurs) {
        return valeurs.stream().collect(Collectors.toMap(ValeurCatalogueVue::id, Function.identity(), (premiere, autre) -> premiere));
    }
}
