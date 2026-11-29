package ca.vinaitsolution.vinamedic.suivi.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.application.mappeur.ListesTravailMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.port.ListeTravailLecture;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.EntreeIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListeTravailIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.NomListeDejaUtilise;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviDejaPrisEnCharge;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.UsagerDejaInscrit;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.ListeTravailRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NaturePortee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Doublure des dépôts du module suivi (VM-09) : listes, entrées et suivis en mémoire, mêmes contrats que les adaptateurs (unicité,
 * écriture conditionnelle nommant l'auteur, tenant étanche, ordre de lecture).
 */
public final class ListesTravailMemoire implements ListeTravailRepository, ListeTravailLecture, EntreeListeRepository,
        SuiviUsagerRepository {

    private final Map<List<Object>, ListeTravail> listes = new LinkedHashMap<>();
    private final Map<EntreeListe.Cle, EntreeListe> entrees = new LinkedHashMap<>();
    private final Map<List<Object>, SuiviUsager> suivis = new LinkedHashMap<>();

    @Override
    public void ajouter(ListeTravail liste) {
        if (nombre(liste.locataire()) >= ListeTravail.MAXIMUM_PAR_TENANT) {
            throw new ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListesTropNombreuses();
        }
        exigerNomLibre(liste);
        listes.put(List.of(liste.locataire(), liste.id()), liste);
    }

    @Override
    public void enregistrer(ListeTravail liste, VersionAgregat versionLue) {
        ListeTravail courante = Optional.ofNullable(listes.get(List.of(liste.locataire(), liste.id())))
                .orElseThrow(ListeTravailIntrouvable::new);
        exigerVersion(courante.revision(), versionLue);
        exigerNomLibre(liste);
        listes.put(List.of(liste.locataire(), liste.id()), liste);
    }

    @Override
    public Optional<ListeTravail> parId(LocataireId locataire, ListeTravailId id) {
        return Optional.ofNullable(listes.get(List.of(locataire, id)));
    }

    @Override
    public long nombre(LocataireId locataire) {
        return listes.values().stream().filter(liste -> liste.locataire().equals(locataire)).count();
    }

    @Override
    public Page<ListeTravailVue> lister(LocataireId locataire, Optional<Set<String>> unitesVisibles, Pagination pagination) {
        List<ListeTravailVue> visibles = listes.values().stream().filter(liste -> liste.locataire().equals(locataire))
                .filter(liste -> liste.portee().nature() != NaturePortee.UNITE || unitesVisibles.map(unites -> unites.contains(
                        liste.portee().unite().orElseThrow().toString())).orElse(true))
                .sorted(Comparator.comparing((ListeTravail liste) -> liste.nom().valeur()).thenComparing(liste -> liste.id().valeur()))
                .map(ListesTravailMappeur::liste).toList();
        return new Page<>(visibles.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), visibles.size());
    }

    @Override
    public void ajouter(EntreeListe entree) {
        if (entrees.containsKey(entree.cle())) {
            throw new UsagerDejaInscrit();
        }
        if (nombre(entree.locataire(), entree.cle().liste()) >= EntreeListe.MAXIMUM_PAR_LISTE) {
            throw new ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListePleine();
        }
        entrees.put(entree.cle(), entree);
    }

    @Override
    public void enregistrer(EntreeListe entree, VersionAgregat versionLue) {
        EntreeListe courante = Optional.ofNullable(entrees.get(entree.cle())).orElseThrow(EntreeIntrouvable::new);
        exigerVersion(courante.revision(), versionLue);
        entrees.put(entree.cle(), entree);
    }

    @Override
    public Optional<EntreeListe> parCle(EntreeListe.Cle cle) {
        return Optional.ofNullable(entrees.get(cle));
    }

    @Override
    public List<EntreeListe> deLaListe(LocataireId locataire, ListeTravailId liste) {
        return entrees.values().stream().filter(entree -> entree.locataire().equals(locataire) && entree.cle().liste().equals(liste))
                .limit(EntreeListe.MAXIMUM_PAR_LISTE).toList();
    }

    @Override
    public long nombre(LocataireId locataire, ListeTravailId liste) {
        return deLaListe(locataire, liste).size();
    }

    @Override
    public void ajouter(SuiviUsager suivi) {
        if (suivis.containsKey(List.of(suivi.locataire(), suivi.usager()))) {
            throw new SuiviDejaPrisEnCharge();
        }
        suivis.put(List.of(suivi.locataire(), suivi.usager()), suivi);
    }

    @Override
    public void enregistrer(SuiviUsager suivi, VersionAgregat versionLue) {
        SuiviUsager courant = Optional.ofNullable(suivis.get(List.of(suivi.locataire(), suivi.usager())))
                .orElseThrow(SuiviIntrouvable::new);
        exigerVersion(courant.revision(), versionLue);
        suivis.put(List.of(suivi.locataire(), suivi.usager()), suivi);
    }

    @Override
    public Optional<SuiviUsager> parUsager(LocataireId locataire, UsagerRef usager) {
        return Optional.ofNullable(suivis.get(List.of(locataire, usager)));
    }

    @Override
    public List<SuiviUsager> desUsagers(LocataireId locataire, Set<UsagerRef> usagers) {
        return suivis.values().stream().filter(suivi -> suivi.locataire().equals(locataire) && usagers.contains(suivi.usager())).toList();
    }

    private void exigerNomLibre(ListeTravail liste) {
        boolean pris = listes.values().stream().anyMatch(autre -> autre.locataire().equals(liste.locataire())
                && !autre.id().equals(liste.id()) && autre.nom().equals(liste.nom()));
        if (pris) {
            throw new NomListeDejaUtilise();
        }
    }

    private static void exigerVersion(Revision courante, VersionAgregat versionLue) {
        Supplier<RuntimeException> concurrente = courante::concurrente;
        if (!courante.version().equals(versionLue)) {
            throw concurrente.get();
        }
    }
}
