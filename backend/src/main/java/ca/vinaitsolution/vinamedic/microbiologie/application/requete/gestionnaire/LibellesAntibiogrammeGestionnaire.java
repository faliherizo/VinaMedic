package ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeDetailVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Joint à une page d'antibiogrammes les libellés en vigueur (EF-02) : une lecture bornée du catalogue des organismes du laboratoire
 * (≤ 200 valeurs) et une lecture indexée par antimicrobien distinct de la page (au plus le nombre de lignes distinctes, borné par
 * le formulaire de l'établissement). Une valeur absente n'a pas de libellé.
 */
public class LibellesAntibiogrammeGestionnaire {

    private final CataloguesLaboratoire laboratoire;
    private final ValeursCatalogue catalogues;
    private final ReferentielAntimicrobiens antimicrobiens;

    public LibellesAntibiogrammeGestionnaire(CataloguesLaboratoire laboratoire, ValeursCatalogue catalogues,
                                        ReferentielAntimicrobiens antimicrobiens) {
        this.laboratoire = laboratoire;
        this.catalogues = catalogues;
        this.antimicrobiens = antimicrobiens;
    }

    public Page<AntibiogrammeDetailVue> detailler(LocataireId locataire, Page<AntibiogrammeVue> page) {
        if (page.elements().isEmpty()) {
            return page.convertir(antibiogramme -> new AntibiogrammeDetailVue(antibiogramme, Map.of(), Map.of()));
        }
        Map<UUID, ValeurCatalogueVue> organismes = organismes(locataire);
        Map<String, AntimicrobienPublieVue> testes = antimicrobiens(locataire, page);
        return page.convertir(antibiogramme -> new AntibiogrammeDetailVue(antibiogramme, organismes, testes));
    }

    /** Valeurs en vigueur (proposées dans les choix) de ce catalogue désigné ; vide s'il ne l'est pas (VM-14). */
    @ReferentielBorne
    public List<ValeurCatalogueVue> valeursEnVigueur(LocataireId locataire, Optional<String> catalogue) {
        return catalogue.map(identifiant -> catalogues.valeurs(locataire, identifiant)).orElse(List.of()).stream()
                .filter(ValeurCatalogueVue::estEnVigueur).toList();
    }

    /** Valeurs du catalogue des organismes du laboratoire, par identifiant ; vide tant qu'il n'est pas désigné. */
    @ReferentielBorne
    public Map<UUID, ValeurCatalogueVue> organismes(LocataireId locataire) {
        List<ValeurCatalogueVue> valeurs = laboratoire.catalogueOrganismes(locataire)
                .map(catalogue -> catalogues.valeurs(locataire, catalogue)).orElse(List.of());
        return valeurs.stream().collect(Collectors.toMap(ValeurCatalogueVue::id, Function.identity(), (premiere, autre) -> premiere));
    }

    /**
     * Antimicrobiens du référentiel de ces codes, une lecture par code distinct ; un code inconnu n'a pas d'entrée. Borné par le
     * formulaire de l'établissement (molécules testées).
     */
    @ReferentielBorne
    public Map<String, AntimicrobienPublieVue> antimicrobiens(LocataireId locataire, Collection<String> codes) {
        return codes.stream().distinct().map(code -> antimicrobiens.parCode(locataire, code)).flatMap(Optional::stream)
                .collect(Collectors.toMap(AntimicrobienPublieVue::code, Function.identity(), (premier, autre) -> premier));
    }

    private Map<String, AntimicrobienPublieVue> antimicrobiens(LocataireId locataire, Page<AntibiogrammeVue> page) {
        return antimicrobiens(locataire, page.elements().stream().flatMap(antibiogramme -> antibiogramme.versions().stream())
                .flatMap(version -> version.sensibilites().stream()).map(AntibiogrammeVue.SensibiliteVue::antimicrobien).toList());
    }
}
