package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresReadmission;
import ca.vinaitsolution.vinamedic.parcours.application.port.MesureReadmissions;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Réadmissions en mémoire, lues sur les séjours d'un {@link SejourRepositoryMemoire} : même contrat que l'adaptateur PostgreSQL. Les
 * identifiants sont départagés sur leur forme canonique, comme l'ordre du type {@code uuid} de PostgreSQL (et non {@code UUID#compareTo}).
 */
public final class MesureReadmissionsMemoire implements MesureReadmissions {

    private final SejourRepositoryMemoire sejours;

    public MesureReadmissionsMemoire(SejourRepositoryMemoire sejours) {
        this.sejours = sejours;
    }

    @Override
    public long sejoursIndex(LocataireId locataire, CriteresReadmission criteres) {
        return index(locataire, criteres).count();
    }

    @Override
    public long readmissions(LocataireId locataire, CriteresReadmission criteres) {
        return appariements(locataire, criteres).size();
    }

    @Override
    public Page<ReadmissionVue> detail(LocataireId locataire, CriteresReadmission criteres) {
        List<ReadmissionVue> toutes = appariements(locataire, criteres);
        return new Page<>(toutes.stream().skip(criteres.pagination().decalage()).limit(criteres.pagination().taille()).toList(),
                criteres.pagination().page(), criteres.pagination().taille(), toutes.size());
    }

    private Stream<Sejour> index(LocataireId locataire, CriteresReadmission criteres) {
        LocalDateTime debut = criteres.debut().atStartOfDay();
        LocalDateTime apres = criteres.fin().plusDays(1).atStartOfDay();
        return sejours.actifs().stream().filter(sejour -> sejour.locataire().equals(locataire)
                && sejour.contexte().installation().valeur().equals(criteres.installation())
                && sejour.sortie().filter(sortie -> !sortie.isBefore(debut) && sortie.isBefore(apres)).isPresent());
    }

    private List<ReadmissionVue> appariements(LocataireId locataire, CriteresReadmission criteres) {
        return index(locataire, criteres)
                .sorted(Comparator.comparing((Sejour sejour) -> sejour.sortie().orElseThrow()).reversed().thenComparing(MesureReadmissionsMemoire::cle))
                .flatMap(sejour -> premiereReadmission(sejour, criteres.delaiJours()).map(readmission -> vue(sejour, readmission)).stream())
                .toList();
    }

    private Optional<Sejour> premiereReadmission(Sejour index, int delaiJours) {
        LocalDateTime sortie = index.sortie().orElseThrow();
        return sejours.actifs().stream().filter(sejour -> sejour.locataire().equals(index.locataire())
                        && sejour.contexte().patient().equals(index.contexte().patient()) && !sejour.id().equals(index.id())
                        && admission(sejour).isAfter(sortie) && !admission(sejour).isAfter(sortie.plusDays(delaiJours)))
                .min(Comparator.comparing(MesureReadmissionsMemoire::admission).thenComparing(MesureReadmissionsMemoire::cle));
    }

    private static ReadmissionVue vue(Sejour index, Sejour readmission) {
        LocalDateTime sortie = index.sortie().orElseThrow();
        return new ReadmissionVue(index.id().valeur(), index.contexte().numero().valeur(), sortie, index.contexte().patient().valeur(),
                Optional.of(readmission.id().valeur()), Optional.of(readmission.contexte().installation().valeur()), admission(readmission),
                ChronoUnit.DAYS.between(sortie.toLocalDate(), admission(readmission).toLocalDate()));
    }

    private static LocalDateTime admission(Sejour sejour) {
        return sejour.historique().mouvements().getFirst().debut();
    }

    private static String cle(Sejour sejour) {
        return sejour.id().valeur().toString();
    }
}
