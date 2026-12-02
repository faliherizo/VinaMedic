package ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.EvenementsLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LectureEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.CompterEvenementsRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ComptesEvenementsVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.LotEvenementsVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Compte des événements positifs (VM-16b, ADR 0059) : premier événement de chaque usager par analyse dans la période ; sur un
 * périmètre d'installations ou d'unités, seuls comptent les résultats dont le séjour était présent dans une unité retenue au
 * prélèvement (présences du parcours) ; un résultat sans séjour ne compte que sur tout le tenant.
 */
public class CompterEvenementsGestionnaire {

    static final int LIMITE = 10_000;

    private final LectureEvenements lecture;
    private final PresencesUnites presences;
    private final RepertoireInstallations repertoire;

    public CompterEvenementsGestionnaire(LectureEvenements lecture, PresencesUnites presences, RepertoireInstallations repertoire) {
        this.lecture = lecture;
        this.presences = presences;
        this.repertoire = repertoire;
    }

    @LectureComposeeBornee(borne = "≤ 10 000 événements positifs et ≤ 10 000 présences sur la période")
    public ComptesEvenementsVue traiter(CompterEvenementsRequete requete) {
        Set<UUID> analyses = identifiants(requete.criteres().analyses());
        if (analyses.isEmpty()) {
            return new ComptesEvenementsVue(List.of(), false);
        }
        LectureEvenements.Fenetre fenetre = new LectureEvenements.Fenetre(requete.du().atStartOfDay(),
                requete.au().plusDays(1).atStartOfDay());
        LotEvenementsVue lus = lecture.lire(requete.locataire(), fenetre, analyses, LIMITE);
        if (lus.depasse()) {
            return ComptesEvenementsVue.DEPASSE;
        }
        return perimetre(requete, fenetre).map(retenu -> compter(lus.elements().stream().filter(retenu).toList()))
                .orElse(ComptesEvenementsVue.DEPASSE);
    }

    /** Ce qui situe un événement dans le périmètre ; vide si les présences dépassent la borne. */
    private Optional<Predicate<LotEvenementsVue.Evenement>> perimetre(CompterEvenementsRequete requete, LectureEvenements.Fenetre fenetre) {
        EvenementsLaboratoire.Criteres criteres = requete.criteres();
        if (criteres.estToutLeTenant()) {
            return Optional.of(evenement -> true);
        }
        Set<String> unites = unitesRetenues(requete.locataire(), criteres);
        if (unites.isEmpty()) {
            return Optional.of(evenement -> false);
        }
        LotPresencesVue lues = presences.presences(requete.locataire(), PresencesUnites.Perimetre.unites(unites),
                new PresencesUnites.Periode(fenetre.debut(), fenetre.fin()), LIMITE);
        if (lues.depasse()) {
            return Optional.empty();
        }
        Map<UUID, List<PresenceUniteVue>> parSejour = lues.elements().stream().collect(Collectors.groupingBy(PresenceUniteVue::sejourId));
        return Optional.of(evenement -> evenement.sejour().map(sejour -> parSejour.getOrDefault(sejour, List.of()).stream()
                .anyMatch(presence -> !evenement.preleveLe().isBefore(presence.debut()) && evenement.preleveLe().isBefore(presence.fin())))
                .orElse(false));
    }

    /** Unités demandées et unités des installations demandées (identifiants lisibles seulement). */
    private Set<String> unitesRetenues(LocataireId locataire, EvenementsLaboratoire.Criteres criteres) {
        Set<UUID> installations = identifiants(criteres.installations());
        Set<String> desInstallations = installations.isEmpty() ? Set.of() : repertoire.unites(locataire).stream()
                .filter(unite -> installations.contains(unite.installationId())).map(UniteVue::id).map(UUID::toString)
                .collect(Collectors.toSet());
        Set<String> demandees = identifiants(criteres.unites()).stream().map(UUID::toString).collect(Collectors.toSet());
        return Stream.concat(desInstallations.stream(), demandees.stream()).collect(Collectors.toSet());
    }

    /** Premier événement de chaque usager par analyse, compté par analyse. */
    private static ComptesEvenementsVue compter(List<LotEvenementsVue.Evenement> retenus) {
        Map<String, Long> parAnalyse = retenus.stream().map(evenement -> List.of(evenement.analyse(), evenement.patient())).distinct()
                .collect(Collectors.groupingBy(paire -> paire.getFirst().toString(), TreeMap::new, Collectors.counting()));
        return new ComptesEvenementsVue(parAnalyse.entrySet().stream()
                .map(entree -> new ComptesEvenementsVue.Compte(entree.getKey(), entree.getValue().intValue())).toList(), false);
    }

    /** Identifiants lisibles ; un identifiant mal formé ne désigne rien. */
    private static Set<UUID> identifiants(Set<String> textes) {
        return textes.stream().flatMap(texte -> lire(texte).stream()).collect(Collectors.toSet());
    }

    private static Optional<UUID> lire(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }
}
