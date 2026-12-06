package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.VentilationSejours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AxeSejourVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PeriodePresenceVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceAxeVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ValeurAxeVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Ventilation des séjours en mémoire, lue sur un {@link SejourRepositoryMemoire} : même contrat que l'adaptateur PostgreSQL, hors
 * traduction des spécialités (libellés vides : aucune correspondance, comme pour un tenant sans référentiel clinique).
 */
public final class VentilationSejoursMemoire implements VentilationSejours {

    private final SejourRepositoryMemoire sejours;

    public VentilationSejoursMemoire(SejourRepositoryMemoire sejours) {
        this.sejours = sejours;
    }

    @Override
    public Map<UUID, ValeurAxeVue> valeurs(LocataireId locataire, AxeSejourVue axe, Set<UUID> identifiants) {
        return sejours.actifs().stream().filter(sejour -> sejour.locataire().equals(locataire) && identifiants.contains(sejour.id().valeur()))
                .filter(sejour -> code(sejour, axe).isPresent())
                .collect(Collectors.toMap(sejour -> sejour.id().valeur(), sejour -> valeur(code(sejour, axe).orElseThrow(), nom(sejour, axe))));
    }

    @Override
    public List<PresenceAxeVue> patientsJours(LocataireId locataire, AxeSejourVue axe, PeriodePresenceVue periode) {
        LocalDate apres = periode.fin().plusDays(1);
        Map<CodeSource, List<Sejour>> parValeur = sejours.actifs().stream().filter(sejour -> sejour.locataire().equals(locataire)
                        && sejour.contexte().installation().valeur().equals(periode.installationId()) && code(sejour, axe).isPresent()
                        && admission(sejour).isBefore(apres) && sortie(sejour).map(sortie -> sortie.isAfter(periode.debut())).orElse(true))
                .collect(Collectors.groupingBy(sejour -> code(sejour, axe).orElseThrow()));
        return parValeur.entrySet().stream().map(groupe -> new PresenceAxeVue(valeur(groupe.getKey(), groupe.getValue().stream()
                        .map(sejour -> nom(sejour, axe)).flatMap(Optional::stream).max(Comparator.naturalOrder())),
                groupe.getValue().stream().mapToLong(sejour -> jours(sejour, periode.debut(), apres)).sum())).toList();
    }

    private static long jours(Sejour sejour, LocalDate debut, LocalDate apres) {
        LocalDate fin = sortie(sejour).filter(sortie -> sortie.isBefore(apres)).orElse(apres);
        LocalDate depart = admission(sejour).isAfter(debut) ? admission(sejour) : debut;
        return Math.max(0, ChronoUnit.DAYS.between(depart, fin));
    }

    private static Optional<CodeSource> code(Sejour sejour, AxeSejourVue axe) {
        return AxeSejourVue.SPECIALITE.equals(axe) ? sejour.clinique().specialite()
                : sejour.clinique().medecinTraitant().map(medecin -> medecin.code());
    }

    private static Optional<String> nom(Sejour sejour, AxeSejourVue axe) {
        return AxeSejourVue.MEDECIN.equals(axe) ? sejour.clinique().medecinTraitant().map(medecin -> medecin.nom()).filter(Objects::nonNull)
                : Optional.empty();
    }

    private static ValeurAxeVue valeur(CodeSource code, Optional<String> nom) {
        return new ValeurAxeVue(code.systeme() + "|" + code.code(), code.code(), nom, Map.of());
    }

    private static LocalDate admission(Sejour sejour) {
        return sejour.historique().mouvements().getFirst().debut().toLocalDate();
    }

    private static Optional<LocalDate> sortie(Sejour sejour) {
        return sejour.sortie().map(sortie -> sortie.toLocalDate());
    }
}
