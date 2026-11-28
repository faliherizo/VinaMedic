package ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumulValides;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresPerimetreCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeCumuleLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.CalculerAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.validator.FiltresCumulValidator;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.AntimicrobienCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.OrganismeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.CompteurCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.PerimetreCumulTropLarge;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CaseCumulee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CompteInterpretations;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Antibiogramme cumulé (EF-18, VM-14) calculé à la lecture (ADR 0046) : filtres validés, paramètres en vigueur du tenant
 * (seuil, spécimens de dépistage), présences dans les unités demandées, compteurs des premiers isolats (une requête), puis
 * filtres de colonnes (antimicrobien, classe ATC : préfixe du code ATC), seuil et libellés en vigueur.
 */
public class CalculerAntibiogrammeCumuleGestionnaire {

    /** Intervalles de présence au plus, pour un filtre d'unité : au-delà, le périmètre est trop large (422). */
    public static final int PRESENCES_MAXIMUM = 20_000;
    private static final String LANGUE_DE_REFERENCE = "fr-CA";

    private final ParametresCumulRepository parametres;
    private final PresencesUnites presences;
    private final AntibiogrammeCumuleLecture lecture;
    private final LibellesAntibiogrammeGestionnaire libelles;

    public CalculerAntibiogrammeCumuleGestionnaire(ParametresCumulRepository parametres, PresencesUnites presences,
                                                   AntibiogrammeCumuleLecture lecture, LibellesAntibiogrammeGestionnaire libelles) {
        this.parametres = parametres;
        this.presences = presences;
        this.lecture = lecture;
        this.libelles = libelles;
    }

    /** Borné par les référentiels du tenant : organismes du catalogue × molécules du formulaire. */
    @ReferentielBorne
    public AntibiogrammeCumuleVue traiter(CalculerAntibiogrammeCumuleRequete requete) {
        LocataireId locataire = requete.locataire();
        CriteresCumulValides critere = FiltresCumulValidator.valider(requete.filtres());
        ParametresCumul enVigueur = parametres.charger(locataire);
        List<CompteurCumulVue> compteurs = lecture.compter(locataire, new CriteresPerimetreCumul(critere.periode(), critere.installations(),
                critere.typesSpecimen(), critere.organismes(), enVigueur.definition().specimensDepistage(),
                presencesDemandees(locataire, critere)));
        Map<String, AntimicrobienPublieVue> referentiel = libelles.antimicrobiens(locataire,
                compteurs.stream().map(CompteurCumulVue::antimicrobien).toList());
        List<CompteurCumulVue> retenus = compteurs.stream()
                .filter(compteur -> estColonneRetenue(critere, compteur.antimicrobien(), referentiel)).toList();
        return new AntibiogrammeCumuleVue(critere.periode(), enVigueur.definition().seuil().valeur(),
                enVigueur.revision().version().numero(), organismes(locataire, compteurs),
                antimicrobiens(retenus, referentiel), retenus.stream().map(compteur -> CaseCumulee.calculer(compteur.organisme(),
                        new CodeAntimicrobien(compteur.antimicrobien()), new CompteInterpretations(compteur.sensibles(),
                                compteur.intermediaires(), compteur.resistants()), enVigueur.definition().seuil())).toList());
    }

    private Optional<List<PresenceUniteVue>> presencesDemandees(LocataireId locataire, CriteresCumulValides critere) {
        if (critere.unites().isEmpty()) {
            return Optional.empty();
        }
        LotPresencesVue lues = presences.presences(locataire, PresencesUnites.Perimetre.unites(critere.unites().stream()
                .map(UUID::toString).collect(Collectors.toSet())), new PresencesUnites.Periode(critere.periode().debut(),
                critere.periode().fin()), PRESENCES_MAXIMUM);
        if (lues.depasse()) {
            throw new PerimetreCumulTropLarge();
        }
        return Optional.of(lues.elements());
    }

    private static boolean estColonneRetenue(CriteresCumulValides critere, String code, Map<String, AntimicrobienPublieVue> referentiel) {
        boolean estDemande = critere.antimicrobiens().isEmpty() || critere.antimicrobiens().contains(new CodeAntimicrobien(code));
        Optional<String> codeAtc = Optional.ofNullable(referentiel.get(code)).map(AntimicrobienPublieVue::codeAtc);
        boolean estDeLaClasse = critere.classesAtc().isEmpty()
                || codeAtc.filter(atc -> critere.classesAtc().stream().anyMatch(atc::startsWith)).isPresent();
        return estDemande && estDeLaClasse;
    }

    private List<OrganismeCumule> organismes(LocataireId locataire, List<CompteurCumulVue> compteurs) {
        if (compteurs.isEmpty()) {
            return List.of();
        }
        Map<UUID, ValeurCatalogueVue> catalogue = libelles.organismes(locataire);
        Map<UUID, Integer> isolats = compteurs.stream().collect(Collectors.toMap(CompteurCumulVue::organisme,
                CompteurCumulVue::isolatsOrganisme, (un, autre) -> un, LinkedHashMap::new));
        return isolats.entrySet().stream().map(entree -> {
            Optional<ValeurCatalogueVue> valeur = Optional.ofNullable(catalogue.get(entree.getKey()));
            return new OrganismeCumule(entree.getKey(), valeur.map(ValeurCatalogueVue::code),
                    valeur.map(ValeurCatalogueVue::libelles).orElse(Map.of()), entree.getValue());
        }).sorted(Comparator.comparingInt(OrganismeCumule::isolats).reversed()
                .thenComparing(organisme -> organisme.libelles().getOrDefault(LANGUE_DE_REFERENCE, ""))
                .thenComparing(OrganismeCumule::id)).toList();
    }

    private static List<AntimicrobienCumule> antimicrobiens(List<CompteurCumulVue> retenus,
                                                            Map<String, AntimicrobienPublieVue> referentiel) {
        return retenus.stream().map(CompteurCumulVue::antimicrobien).distinct().map(code -> {
            Optional<AntimicrobienPublieVue> connu = Optional.ofNullable(referentiel.get(code));
            return new AntimicrobienCumule(code, connu.map(AntimicrobienPublieVue::abreviation),
                    connu.map(AntimicrobienPublieVue::libelles).orElse(Map.of()), connu.map(AntimicrobienPublieVue::classeAtc));
        }).sorted(Comparator.comparing((AntimicrobienCumule colonne) -> colonne.classeAtc().orElse(""))
                .thenComparing(AntimicrobienCumule::code)).toList();
    }
}
