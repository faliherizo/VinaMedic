package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.StructureInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationStructureVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPopulationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.LotAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Doublure des quatre ports lus par la consommation (pharmacie, parcours, organisation) ; même contrat que les adaptateurs SQL
 * ({@link PortsPubliesVm07Contrat}) : période en jours inclus, ordres, limite et dépassement, isolation par tenant. Les
 * administrations confiées sont en vigueur ; les présences sont déjà reconstituées des mouvements.
 */
public final class SourcesConsommationMemoire implements AdministrationsAntimicrobiens, CatalogueDdd, PresencesUnites,
        StructureInstallations {

    /** Ordre des UUID de PostgreSQL (octets non signés), qui est celui de leur forme textuelle. */
    private static final Comparator<UUID> ORDRE_UUID = Comparator.comparing(UUID::toString);

    private final List<Confie<AdministrationPopulationVue>> administrations = new ArrayList<>();
    private final List<Confie<AntimicrobienDddVue>> antimicrobiens = new ArrayList<>();
    private final List<Confie<PresenceUniteVue>> presences = new ArrayList<>();
    private final List<Confie<InstallationStructureVue>> installations = new ArrayList<>();

    public void administrer(LocataireId locataire, AdministrationPopulationVue administration) {
        administrations.add(new Confie<>(locataire, administration));
    }

    public void antimicrobien(LocataireId locataire, AntimicrobienDddVue antimicrobien) {
        antimicrobiens.add(new Confie<>(locataire, antimicrobien));
    }

    public void presence(LocataireId locataire, PresenceUniteVue presence) {
        presences.add(new Confie<>(locataire, presence));
    }

    public void installation(LocataireId locataire, InstallationStructureVue installation) {
        installations.add(new Confie<>(locataire, installation));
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
    public List<AntimicrobienDddVue> antimicrobiens(LocataireId locataire) {
        return du(antimicrobiens, locataire).sorted(Comparator.comparing(AntimicrobienDddVue::code)).limit(MAXIMUM)
                .map(SourcesConsommationMemoire::dddTriees).toList();
    }

    @Override
    public LotPresencesVue presences(LocataireId locataire, LocalDate du, LocalDate au, int limite) {
        LocalDateTime debut = du.atStartOfDay();
        LocalDateTime fin = au.plusDays(1).atStartOfDay();
        List<PresenceUniteVue> lues = du(presences, locataire)
                .filter(presence -> presence.debut().isBefore(fin) && presence.fin().map(debut::isBefore).orElse(true))
                .sorted(Comparator.comparing(PresenceUniteVue::sejourId, ORDRE_UUID).thenComparing(PresenceUniteVue::debut))
                .toList();
        return new LotPresencesVue(lues.stream().limit(limite).toList(), lues.size() > limite);
    }

    @Override
    public List<InstallationStructureVue> installations(LocataireId locataire) {
        return du(installations, locataire).sorted(Comparator.comparing(InstallationStructureVue::code))
                .map(installation -> new InstallationStructureVue(installation.id(), installation.code(), installation.nom(),
                        installation.unites().stream().sorted(Comparator.comparing(UniteVue::code)).toList()))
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

    private static <T> Stream<T> du(List<Confie<T>> confies, LocataireId locataire) {
        return confies.stream().filter(confie -> confie.locataire().equals(locataire)).map(Confie::element);
    }

    /** Élément confié à la doublure dans un tenant. */
    private record Confie<T>(LocataireId locataire, T element) {
    }
}
