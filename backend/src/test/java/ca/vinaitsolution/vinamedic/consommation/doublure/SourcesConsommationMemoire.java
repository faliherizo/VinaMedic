package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPopulationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.CatalogueDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.LotAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Doublure des ports lus par la consommation (pharmacie, parcours, organisation) ; même contrat que les adaptateurs SQL
 * ({@link PortsPubliesVm07Contrat}) : période en jours inclus, ordres, limite et dépassement, isolation par tenant. Les
 * administrations confiées sont en vigueur ; les présences sont déjà reconstituées des mouvements (fin {@code MAX} : en cours).
 */
public final class SourcesConsommationMemoire implements AdministrationsAntimicrobiens, CatalogueDdd, PresencesUnites,
        RepertoireInstallations {

    /** Ordre des UUID de PostgreSQL (octets non signés), qui est celui de leur forme textuelle. */
    private static final Comparator<UUID> ORDRE_UUID = Comparator.comparing(UUID::toString);

    private final List<Confie<AdministrationPopulationVue>> administrations = new ArrayList<>();
    private final List<Confie<AntimicrobienDddVue>> antimicrobiens = new ArrayList<>();
    private final List<Confie<PresenceUniteVue>> presences = new ArrayList<>();
    private final List<Confie<InstallationVue>> installations = new ArrayList<>();
    private final List<Confie<UniteVue>> unites = new ArrayList<>();

    public void administrer(LocataireId locataire, AdministrationPopulationVue administration) {
        administrations.add(new Confie<>(locataire, administration));
    }

    public void antimicrobien(LocataireId locataire, AntimicrobienDddVue antimicrobien) {
        antimicrobiens.add(new Confie<>(locataire, antimicrobien));
    }

    public void presence(LocataireId locataire, PresenceUniteVue presence) {
        presences.add(new Confie<>(locataire, presence));
    }

    public void installation(LocataireId locataire, InstallationVue installation, List<UniteVue> unitesDeLInstallation) {
        installations.add(new Confie<>(locataire, installation));
        unitesDeLInstallation.forEach(unite -> unites.add(new Confie<>(locataire, unite)));
    }

    @Override
    public LotAdministrationsVue enVigueur(LocataireId locataire, PeriodeAdministrationsVue periode, Set<String> codes,
                                           int limite) {
        return lot(locataire, periode, administration -> codes.isEmpty() || codes.contains(administration.antimicrobienCode()),
                limite);
    }

    @Override
    public LotAdministrationsVue duPatient(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode,
                                           int limite) {
        return lot(locataire, periode, administration -> administration.patientId().toString().equals(patientId), limite);
    }

    @Override
    public CatalogueDddVue antimicrobiens(LocataireId locataire) {
        List<AntimicrobienDddVue> tous = du(antimicrobiens, locataire).sorted(Comparator.comparing(AntimicrobienDddVue::code))
                .map(SourcesConsommationMemoire::dddTriees).toList();
        return new CatalogueDddVue(tous.stream().limit(MAXIMUM).toList(), tous.size() > MAXIMUM);
    }

    @Override
    public LotPresencesVue presences(LocataireId locataire, Perimetre perimetre, Periode periode, int limite) {
        List<PresenceUniteVue> lues = du(presences, locataire)
                .filter(presence -> perimetre.unites().map(retenues -> retenues.contains(presence.uniteId().toString()))
                        .orElse(true))
                .filter(presence -> presence.debut().isBefore(periode.fin()) && presence.fin().isAfter(periode.debut()))
                .sorted(Comparator.comparing(PresenceUniteVue::sejourId, ORDRE_UUID).thenComparing(PresenceUniteVue::debut))
                .map(presence -> new PresenceUniteVue(presence.sejourId(), presence.patientId(), presence.installationId(),
                        presence.uniteId(), max(presence.debut(), periode.debut()), min(presence.fin(), periode.fin())))
                .toList();
        return new LotPresencesVue(lues.stream().limit(limite).toList(), lues.size() > limite);
    }

    @Override
    public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
        return du(installations, locataire).filter(installation -> installation.id().toString().equals(installationId)).findFirst();
    }

    @Override
    public Optional<UniteVue> unite(LocataireId locataire, String installationId, String codeUnite) {
        return du(unites, locataire).filter(unite -> unite.installationId().toString().equals(installationId)
                && unite.code().equals(codeUnite)).findFirst();
    }

    @Override
    public List<InstallationVue> installations(LocataireId locataire) {
        return du(installations, locataire).sorted(Comparator.comparing(InstallationVue::code)).toList();
    }

    @Override
    public List<UniteVue> unites(LocataireId locataire) {
        Map<UUID, String> codes = installations(locataire).stream()
                .collect(Collectors.toMap(InstallationVue::id, InstallationVue::code));
        return du(unites, locataire).filter(unite -> codes.containsKey(unite.installationId()))
                .sorted(Comparator.comparing((UniteVue unite) -> codes.get(unite.installationId())).thenComparing(UniteVue::code))
                .toList();
    }

    private LotAdministrationsVue lot(LocataireId locataire, PeriodeAdministrationsVue periode,
                                      Predicate<AdministrationPopulationVue> retenue, int limite) {
        List<AdministrationPopulationVue> lues = du(administrations, locataire)
                .filter(administration -> !administration.jour().isBefore(periode.du())
                        && !administration.jour().isAfter(periode.au()))
                .filter(retenue).sorted(Comparator.comparing(AdministrationPopulationVue::administreeLe)).toList();
        return new LotAdministrationsVue(lues.stream().limit(limite).toList(), lues.size() > limite);
    }

    private static AntimicrobienDddVue dddTriees(AntimicrobienDddVue antimicrobien) {
        return new AntimicrobienDddVue(antimicrobien.code(), antimicrobien.abreviation(), antimicrobien.libelles(),
                antimicrobien.codeAtc(), antimicrobien.classeAtc(), antimicrobien.ddd().stream()
                .sorted(Comparator.comparing(DddVue::voie).thenComparing(DddVue::effetDu)).toList());
    }

    private static LocalDateTime max(LocalDateTime un, LocalDateTime autre) {
        return un.isAfter(autre) ? un : autre;
    }

    private static LocalDateTime min(LocalDateTime un, LocalDateTime autre) {
        return un.isBefore(autre) ? un : autre;
    }

    private static <T> Stream<T> du(List<Confie<T>> confies, LocataireId locataire) {
        return confies.stream().filter(confie -> confie.locataire().equals(locataire)).map(Confie::element);
    }

    /** Élément confié à la doublure dans un tenant. */
    private record Confie<T>(LocataireId locataire, T element) {
    }
}
