package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammePublieVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PeriodePrelevementVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinamedic.suivi.application.mappeur.LibellesMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.vue.LigneTempsVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FenetreJours;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FuseauPlateforme;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cultures et analyses suivies de la ligne du temps (VM-08, CA-1, CA-3, CA-4) : laboratoire (cultures toutes versions, mesures de la
 * version courante), microbiologie (isolats de la version courante rattachés à leur culture), libellés du tenant. Lectures bornées :
 * {@value #CULTURES_MAXIMALES} cultures, {@value #ANTIBIOGRAMMES_MAXIMAUX} antibiogrammes, {@value #MESURES_MAXIMALES} mesures.
 */
public class CompositionResultats {

    public static final int CULTURES_MAXIMALES = 500;
    public static final int ANTIBIOGRAMMES_MAXIMAUX = 1_000;
    public static final int MESURES_MAXIMALES = 5_000;

    private final ResultatsPatient resultats;
    private final HistoriqueAntibiogrammes antibiogrammes;
    private final LibellesLigneTemps libelles;
    private final FuseauPlateforme fuseau;

    public CompositionResultats(ResultatsPatient resultats, HistoriqueAntibiogrammes antibiogrammes,
                                           LibellesLigneTemps libelles, FuseauPlateforme fuseau) {
        this.resultats = resultats;
        this.antibiogrammes = antibiogrammes;
        this.libelles = libelles;
        this.fuseau = fuseau;
    }

    /**
     * Cultures prélevées dans la fenêtre ou dont une version y a été reçue ; leurs isolats (antibiogrammes prélevés depuis le premier
     * prélèvement lu), sauf si la microbiologie est désactivée pour le tenant.
     */
    public List<LigneTempsVue.CultureVue> cultures(LocataireId locataire, UUID patient, FenetreJours fenetre, boolean avecIsolats) {
        List<CulturePublieeVue> cultures = resultats.cultures(locataire, patient.toString(), periode(fenetre), CULTURES_MAXIMALES);
        if (cultures.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<AntibiogrammePublieVue>> isolats = avecIsolats ? isolats(locataire, patient, cultures, fenetre) : Map.of();
        Libelles noms = new Libelles(libelles.specimens(locataire), libelles.organismes(locataire),
                libelles.antimicrobiens(locataire, isolats.values().stream().flatMap(List::stream)
                        .flatMap(isolat -> isolat.sensibilites().stream()).map(AntibiogrammeVue.SensibiliteVue::antimicrobien)
                        .toList()));
        return cultures.stream().map(culture -> culture(culture, isolats.getOrDefault(culture.resultat(), List.of()), noms))
                .toList();
    }

    public List<LigneTempsVue.AnalyseVue> analyses(LocataireId locataire, UUID patient, FenetreJours fenetre) {
        List<MesurePublieeVue> mesures = resultats.mesures(locataire, patient.toString(), periode(fenetre), MESURES_MAXIMALES);
        if (mesures.isEmpty()) {
            return List.of();
        }
        List<ValeurCatalogueVue> catalogue = libelles.analyses(locataire);
        Map<UUID, ValeurCatalogueVue> parId = catalogue.stream().collect(Collectors.toMap(ValeurCatalogueVue::id, valeur -> valeur));
        Map<UUID, List<MesurePublieeVue>> parAnalyse = mesures.stream().collect(Collectors.groupingBy(MesurePublieeVue::analyse));
        return parAnalyse.entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<UUID, List<MesurePublieeVue>> serie) -> rang(catalogue, serie.getKey()))
                        .thenComparing(Map.Entry::getKey))
                .map(serie -> new LigneTempsVue.AnalyseVue(LibellesMappeur.valeur(serie.getKey(), parId),
                        serie.getValue().stream().map(mesure -> new LigneTempsVue.MesureVue(mesure.resultat(), mesure.preleveLe(),
                                mesure.preleveLe().toLocalDate(), mesure.valeur(), mesure.nombre(), mesure.unite(),
                                mesure.statut())).toList()))
                .toList();
    }

    /** Prélèvement sur les jours de la fenêtre ; réception sur les mêmes jours civils, dans le fuseau de la plateforme. */
    private PeriodeResultatsVue periode(FenetreJours fenetre) {
        return new PeriodeResultatsVue(fenetre.debut(), fenetre.finExclue(), fuseau.debutDu(fenetre.du()),
                fuseau.debutDu(fenetre.au().plusDays(1)));
    }

    /** Antibiogrammes prélevés du premier prélèvement des cultures lues à la fin de la fenêtre, rattachés par résultat. */
    private Map<UUID, List<AntibiogrammePublieVue>> isolats(LocataireId locataire, UUID patient, List<CulturePublieeVue> cultures,
                                                            FenetreJours fenetre) {
        LocalDateTime premier = cultures.stream().map(CulturePublieeVue::preleveLe).min(Comparator.naturalOrder())
                .filter(prelevement -> prelevement.isBefore(fenetre.debut())).orElse(fenetre.debut());
        return antibiogrammes.duPatient(locataire, patient.toString(), new PeriodePrelevementVue(premier, fenetre.finExclue()),
                ANTIBIOGRAMMES_MAXIMAUX).stream().collect(Collectors.groupingBy(AntibiogrammePublieVue::resultat));
    }

    /** Rang dans le catalogue ; une analyse retirée du catalogue vient après les autres. */
    private static int rang(List<ValeurCatalogueVue> catalogue, UUID analyse) {
        int rang = catalogue.stream().map(ValeurCatalogueVue::id).toList().indexOf(analyse);
        return rang < 0 ? Integer.MAX_VALUE : rang;
    }

    private LigneTempsVue.CultureVue culture(CulturePublieeVue culture, List<AntibiogrammePublieVue> isolats, Libelles noms) {
        return new LigneTempsVue.CultureVue(culture.resultat(), LibellesMappeur.valeur(culture.typeSpecimen(), noms.specimens),
                culture.preleveLe(), culture.preleveLe().toLocalDate(), culture.versions().stream()
                .map(version -> new LigneTempsVue.VersionCultureVue(version.numero(), version.statut(), version.recuLe(),
                        fuseau.jourDe(version.recuLe()), version.organismes().stream()
                        .map(organisme -> LibellesMappeur.valeur(organisme, noms.organismes)).toList())).toList(),
                isolats.stream().map(isolat -> new LigneTempsVue.IsolatVue(LibellesMappeur.valeur(isolat.organisme(),
                        noms.organismes), isolat.statut(), isolat.version(), isolat.sensibilites().stream()
                        .map(ligne -> new LigneTempsVue.SensibiliteVue(LibellesMappeur.antimicrobien(ligne.antimicrobien(),
                                noms.antimicrobiens), ligne.interpretation())).toList())).toList());
    }

    /** Libellés lus une fois pour toutes les cultures de la fenêtre (classe : aucun accesseur public). */
    private static final class Libelles {

        private final Map<UUID, ValeurCatalogueVue> specimens;
        private final Map<UUID, ValeurCatalogueVue> organismes;
        private final Map<String, AntimicrobienPublieVue> antimicrobiens;

        private Libelles(Map<UUID, ValeurCatalogueVue> specimens, Map<UUID, ValeurCatalogueVue> organismes,
                         Map<String, AntimicrobienPublieVue> antimicrobiens) {
            this.specimens = specimens;
            this.organismes = organismes;
            this.antimicrobiens = antimicrobiens;
        }
    }
}
