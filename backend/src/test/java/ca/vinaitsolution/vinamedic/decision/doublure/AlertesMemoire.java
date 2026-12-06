package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.port.AlertesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.SituationCle;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TransitionAlerte;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Doublure en mémoire des alertes (écriture, lecture, port publié) : mêmes garanties observables que l'adaptateur — une alerte
 * ouverte par usager × règle, écriture refusée sur une version dépassée, historique en ajout seul, tri par rang puis constat.
 */
public final class AlertesMemoire implements AlerteRepository, AlerteLecture, AlertesUsagers {

    /** Ligne enregistrée d'une alerte. */
    private record Ligne(Alerte.Identite identite, Emission emission,
                         Alerte.Suivi suivi, Revision revision) {
    }

    private final Map<AlerteId, Ligne> lignes = new LinkedHashMap<>();
    private final Map<AlerteId, List<TransitionAlerte>> historique = new LinkedHashMap<>();
    private final ReglesMemoire regles;

    public AlertesMemoire(ReglesMemoire regles) {
        this.regles = regles;
    }

    public List<TransitionAlerte> historique(AlerteId id) {
        return List.copyOf(historique.getOrDefault(id, List.of()));
    }

    @Override
    public SituationCle verrouiller(LocataireId locataire, PatientRef patient, RegleId regle) {
        List<Ligne> cle = lignes.values().stream().filter(ligne -> ligne.identite().cle().locataire().equals(locataire)
                && ligne.identite().cle().patient().equals(patient) && ligne.identite().cle().regle().equals(regle)).toList();
        return new SituationCle(cle.stream().filter(ligne -> ligne.suivi().etat().estOuverte()).findFirst().map(this::alerte),
                cle.stream().flatMap(ligne -> ligne.suivi().closeDu().stream()).max(Comparator.naturalOrder()));
    }

    @Override
    public void ajouter(Alerte alerte) {
        boolean ouverteExistante = lignes.values().stream().anyMatch(ligne -> ligne.identite().cle().equals(alerte.identite().cle())
                && ligne.suivi().etat().estOuverte());
        if (ouverteExistante) {
            throw new IllegalStateException("Une alerte ouverte existe déjà pour cette clé");
        }
        lignes.put(alerte.id(), new Ligne(alerte.identite(), alerte.emission(), alerte.suivi(), alerte.revision()));
        historique.put(alerte.id(), new ArrayList<>(alerte.transitionsNouvelles()));
    }

    @Override
    public void enregistrer(Alerte alerte) {
        Ligne ligne = Optional.ofNullable(lignes.get(alerte.id())).filter(trouvee -> trouvee.identite().cle().locataire()
                .equals(alerte.locataire())).orElseThrow(AlerteIntrouvable::new);
        if (alerte.estModifiee() && !ligne.revision().version().equals(alerte.versionChargee())) {
            throw ligne.revision().concurrente();
        }
        Ligne constat = alerte.estConstatee() ? new Ligne(ligne.identite(), alerte.emission(), new Alerte.Suivi(ligne.suivi().etat(),
                ligne.suivi().reporteeAu(), ligne.suivi().nouvelleDu(), ligne.suivi().closeDu(), ligne.suivi().emiseLe(),
                alerte.suivi().constateLe()), ligne.revision()) : ligne;
        Ligne etat = alerte.estModifiee() ? new Ligne(ligne.identite(), constat.emission(), new Alerte.Suivi(alerte.suivi().etat(),
                alerte.suivi().reporteeAu(), alerte.suivi().nouvelleDu(), alerte.suivi().closeDu(), ligne.suivi().emiseLe(),
                constat.suivi().constateLe()), alerte.revision()) : constat;
        lignes.put(alerte.id(), etat);
        historique.get(alerte.id()).addAll(alerte.transitionsNouvelles());
    }

    @Override
    public Optional<Alerte> parId(LocataireId locataire, AlerteId id) {
        return ligne(locataire, id.valeur()).map(this::alerte);
    }

    @Override
    public Page<AlerteVue> lister(LocataireId locataire, CriteresAlertes criteres) {
        List<AlerteVue> retenues = duTenant(locataire)
                .filter(ligne -> criteres.filtres().retient(ligne.suivi().etat(), ligne.emission().priorite().code(),
                        codeDeRegle(ligne)))
                .filter(ligne -> !criteres.nouvellesDuJour() || alerte(ligne).estNouvelleDuJour(criteres.jour()))
                .filter(ligne -> criteres.patient().map(ligne.identite().cle().patient()::equals).orElse(true))
                .filter(ligne -> criteres.retientUsager(ligne.identite().cle().patient()))
                .sorted(ordre()).map(ligne -> vue(ligne, criteres.jour())).toList();
        return page(retenues, criteres.pagination());
    }

    @Override
    public Optional<AlerteVue> parId(LocataireId locataire, AlerteId id, LocalDate jour) {
        return ligne(locataire, id.valeur()).map(ligne -> vue(ligne, jour));
    }

    @Override
    public Page<AlertePublieeVue> ouvertes(LocataireId locataire, String patientId, Pagination pagination) {
        List<AlertePublieeVue> ouvertes = duTenant(locataire).filter(ligne -> ligne.suivi().etat().estOuverte()
                        && ligne.identite().cle().patient().valeur().toString().equals(patientId))
                .sorted(ordre()).map(ligne -> publiee(vue(ligne, LocalDate.EPOCH))).toList();
        return page(ouvertes, pagination);
    }

    @Override
    public Optional<AlertePublieeVue> parId(LocataireId locataire, String alerteId) {
        return lignes.values().stream().filter(ligne -> ligne.identite().id().valeur().toString().equals(alerteId)
                && ligne.identite().cle().locataire().equals(locataire)).findFirst().map(ligne -> publiee(vue(ligne, LocalDate.EPOCH)));
    }

    /** Usagers dont une alerte reportée est échue au jour donné (lu par la doublure de la boîte du dépistage). */
    public List<PatientRef> usagersAuxReportsEchus(LocataireId locataire, LocalDate jour) {
        return duTenant(locataire).filter(ligne -> ligne.suivi().reporteeAu().filter(date -> !date.isAfter(jour)).isPresent())
                .map(ligne -> ligne.identite().cle().patient()).distinct().toList();
    }

    private Stream<Ligne> duTenant(LocataireId locataire) {
        return lignes.values().stream().filter(ligne -> ligne.identite().cle().locataire().equals(locataire));
    }

    private Optional<Ligne> ligne(LocataireId locataire, UUID id) {
        return Optional.ofNullable(lignes.get(new AlerteId(id))).filter(ligne -> ligne.identite().cle().locataire().equals(locataire));
    }

    private Alerte alerte(Ligne ligne) {
        return new Alerte(ligne.identite(), ligne.emission(), ligne.suivi(), new Alerte.Enregistrement(ligne.revision(),
                historique.get(ligne.identite().id()).size()));
    }

    private static Comparator<Ligne> ordre() {
        return Comparator.comparingInt((Ligne ligne) -> ligne.emission().priorite().rang())
                .thenComparing((Ligne ligne) -> ligne.suivi().constateLe(), Comparator.reverseOrder())
                .thenComparing(ligne -> ligne.identite().id().valeur());
    }

    private String codeDeRegle(Ligne ligne) {
        return regles.parId(ligne.identite().cle().locataire(), ligne.identite().cle().regle()).orElseThrow().identite().code().valeur();
    }

    private AlerteVue vue(Ligne ligne, LocalDate jour) {
        RegleDepistage regle = regles.parId(ligne.identite().cle().locataire(), ligne.identite().cle().regle()).orElseThrow();
        return new AlerteVue(ligne.identite().id().valeur(), ligne.identite().cle().patient().valeur(),
                new AlerteVue.RegleResumeVue(regle.id().valeur(), regle.identite().code().valeur(), regle.libelles().parLangue()),
                ligne.emission().versionRegle(), ligne.emission().strategie().name(), ligne.emission().nature().name(),
                ligne.emission().priorite().code(), ligne.emission().priorite().rang(), ligne.suivi().etat().name(),
                ligne.suivi().reporteeAu(), ligne.emission().motif().code(), ligne.emission().motif().arguments(),
                ligne.emission().suggestion().parLangue(), alerte(ligne).estNouvelleDuJour(jour), ligne.suivi().emiseLe(),
                ligne.suivi().constateLe(), ligne.revision().version().numero());
    }

    private static AlertePublieeVue publiee(AlerteVue alerte) {
        return new AlertePublieeVue(alerte.id(), alerte.patientId(), alerte.regle().id(), alerte.regle().code(), alerte.strategie(),
                alerte.nature(), alerte.prioriteCode(), alerte.prioriteRang(), alerte.etat(), alerte.motifCode(),
                alerte.motifArguments(), alerte.emiseLe(), alerte.constateLe());
    }

    private static <T> Page<T> page(List<T> elements, Pagination pagination) {
        return new Page<>(elements.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), elements.size());
    }
}
