package ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Classement;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Mesure;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ObservationRecue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Traduit les codes du système source en valeurs du tenant (ST-01 bis, règle 5) par les correspondances en vigueur, dans les
 * catalogues que le tenant a désignés ; un code sans correspondance n'a jamais de valeur par défaut. Les analyses suivies (VM-08) :
 * OBX dont le code a une correspondance dans le catalogue désigné pour {@value ResultatsPatient#ROLE_ANALYSES_SUIVIES} et dont la
 * valeur est numérique ; une OBX non suivie n'est pas une erreur, et sans désignation rien n'est retenu. Culture : code OBR-4.1
 * traduit dans le catalogue désigné pour {@value ResultatsPatient#ROLE_ANALYSES_CULTURE} ; un OBR enfant garde son parent.
 */
public class TraductionResultatGestionnaire {

    private final ParametresLaboratoireRepository parametres;
    private final ValeursCatalogue catalogues;
    private final DesignationsCatalogues designations;

    public TraductionResultatGestionnaire(ParametresLaboratoireRepository parametres, ValeursCatalogue catalogues,
                                          DesignationsCatalogues designations) {
        this.parametres = parametres;
        this.catalogues = catalogues;
        this.designations = designations;
    }

    public VersionResultat.Constats constats(LocataireId locataire, ResultatRecuVue recu) {
        ParametresLaboratoire courants = parametres.charger(locataire);
        Origine origine = new Origine(locataire, recu.systemeSource());
        ValeurRef specimen = origine.traduire(courants.exigerCatalogueSpecimens(), recu.codeSpecimen(),
                CorrespondanceAbsente::specimen);
        List<String> codesOrganismes = courants.organismesParmi(recu.observations().stream()
                .map(observation -> new ObservationRecue(observation.code(), observation.valeur())).toList());
        List<ValeurRef> organismes = codesOrganismes.stream()
                .map(code -> origine.traduire(courants.exigerCatalogueOrganismes(), code, CorrespondanceAbsente::organisme))
                .distinct().toList();
        return new VersionResultat.Constats(specimen, recu.preleveLe(), organismes, mesures(origine, recu),
                new Classement(estCulture(origine, recu.demande().codeAnalyse()), recu.demande().identifiantParent()));
    }

    /** Culture si le code de l'analyse demandée se traduit dans le catalogue désigné des analyses de culture (classement positif). */
    private boolean estCulture(Origine origine, String codeAnalyse) {
        Optional<UUID> catalogue = designations.designe(origine.locataire, ResultatsPatient.ROLE_ANALYSES_CULTURE);
        return !codeAnalyse.isEmpty() && catalogue.flatMap(id -> origine.chercher(new CatalogueRef(id), codeAnalyse)).isPresent();
    }

    /** Première mesure numérique de chaque analyse suivie, au plus {@value VersionResultat.Constats#MESURES_MAXIMALES}. */
    private List<Mesure> mesures(Origine origine, ResultatRecuVue recu) {
        Optional<UUID> catalogue = designations.designe(origine.locataire, ResultatsPatient.ROLE_ANALYSES_SUIVIES);
        if (catalogue.isEmpty()) {
            return List.of();
        }
        CatalogueRef analyses = new CatalogueRef(catalogue.get());
        Set<ValeurRef> vues = new HashSet<>();
        return recu.observations().stream()
                .flatMap(observation -> ValeurMesuree.lire(observation.valeur()).flatMap(valeur -> origine.chercher(analyses,
                        observation.code()).map(analyse -> new Mesure(analyse, valeur, Mesure.unite(observation.unite()))))
                        .stream())
                .filter(mesure -> vues.add(mesure.analyse()))
                .limit(VersionResultat.Constats.MESURES_MAXIMALES).toList();
    }

    /** Le tenant et le système source dont les codes sont traduits. */
    private final class Origine {

        private final LocataireId locataire;
        private final String systemeSource;

        private Origine(LocataireId locataire, String systemeSource) {
            this.locataire = locataire;
            this.systemeSource = systemeSource;
        }

        private ValeurRef traduire(CatalogueRef catalogue, String code, Supplier<CorrespondanceAbsente> absente) {
            return chercher(catalogue, code).orElseThrow(absente);
        }

        private Optional<ValeurRef> chercher(CatalogueRef catalogue, String code) {
            return catalogues.resoudre(locataire, catalogue.valeur().toString(), systemeSource, code)
                    .map(vue -> new ValeurRef(vue.id()));
        }
    }
}
