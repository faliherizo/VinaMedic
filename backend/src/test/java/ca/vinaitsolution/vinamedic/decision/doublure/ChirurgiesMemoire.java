package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresChirurgies;
import ca.vinaitsolution.vinamedic.decision.application.port.ActesChirurgicaux;
import ca.vinaitsolution.vinamedic.decision.application.port.ChirurgieLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.LotCasChirurgicauxVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ChirurgieIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Doublure en mémoire des cas chirurgicaux (écriture, lecture, chirurgies jugées) : mêmes garanties observables que les
 * adaptateurs — tenant cloisonné, annulation refusée sur une version dépassée en nommant l'auteur, chirurgies annulées jamais
 * jugées, tri et bornes identiques.
 */
public final class ChirurgiesMemoire implements ChirurgieRepository, ChirurgieLecture, ActesChirurgicaux {

    private final Map<ChirurgieId, Chirurgie> lignes = new LinkedHashMap<>();

    @Override
    public void ajouter(Chirurgie chirurgie) {
        lignes.put(chirurgie.id(), copie(chirurgie));
    }

    @Override
    public void annuler(Chirurgie chirurgie) {
        Chirurgie enregistree = Optional.ofNullable(lignes.get(chirurgie.id()))
                .filter(ligne -> ligne.locataire().equals(chirurgie.locataire())).orElseThrow(ChirurgieIntrouvable::new);
        if (!enregistree.revision().version().equals(chirurgie.versionChargee()) || enregistree.annulation().isPresent()) {
            throw enregistree.revision().concurrente();
        }
        lignes.put(chirurgie.id(), copie(chirurgie));
    }

    @Override
    public Optional<Chirurgie> parId(LocataireId locataire, ChirurgieId id) {
        return Optional.ofNullable(lignes.get(id)).filter(ligne -> ligne.locataire().equals(locataire)).map(ChirurgiesMemoire::copie);
    }

    @Override
    public Page<ChirurgieVue> lister(LocataireId locataire, CriteresChirurgies criteres) {
        List<ChirurgieVue> retenues = du(locataire).filter(ligne -> criteres.patient().map(ligne.identite().patient()::equals)
                        .orElse(true)).filter(dans(criteres.du().orElse(LocalDate.MIN), criteres.au().orElse(LocalDate.MAX)))
                .sorted(Comparator.comparing((Chirurgie ligne) -> ligne.faits().incisionLe()).reversed()
                        .thenComparing(ligne -> ligne.id().valeur()))
                .map(ChirurgiesMemoire::vue).toList();
        return new Page<>(retenues.stream().skip(criteres.pagination().decalage()).limit(criteres.pagination().taille()).toList(),
                criteres.pagination().page(), criteres.pagination().taille(), retenues.size());
    }

    @Override
    public Optional<ChirurgieVue> lire(LocataireId locataire, ChirurgieId id) {
        return parId(locataire, id).map(ChirurgiesMemoire::vue);
    }

    @Override
    public List<ActeChirurgical> recents(LocataireId locataire, PatientRef patient, LocalDate du, LocalDate au) {
        return du(locataire).filter(ligne -> ligne.annulation().isEmpty() && ligne.identite().patient().equals(patient))
                .filter(dans(du, au)).sorted(Comparator.comparing((Chirurgie ligne) -> ligne.faits().incisionLe()).reversed())
                .limit(ACTES_MAXIMUM).map(Chirurgie::acte).toList();
    }

    @Override
    public LotCasChirurgicauxVue dansLaPeriode(LocataireId locataire, LocalDate du, LocalDate au, int limite) {
        List<LotCasChirurgicauxVue.CasChirurgical> lus = du(locataire).filter(ligne -> ligne.annulation().isEmpty())
                .filter(dans(du, au)).sorted(Comparator.comparing(ligne -> ligne.faits().incisionLe()))
                .map(ligne -> new LotCasChirurgicauxVue.CasChirurgical(ligne.id().valeur(), ligne.identite().patient().valeur(),
                        ligne.faits().typeChirurgie(), ligne.faits().incisionLe(), ligne.faits().finLe())).toList();
        return new LotCasChirurgicauxVue(lus.stream().limit(limite).toList(), lus.size() > limite);
    }

    private java.util.stream.Stream<Chirurgie> du(LocataireId locataire) {
        return lignes.values().stream().filter(ligne -> ligne.locataire().equals(locataire));
    }

    private static Predicate<Chirurgie> dans(LocalDate du, LocalDate au) {
        return ligne -> !ligne.faits().incisionLe().toLocalDate().isBefore(du) && !ligne.faits().incisionLe().toLocalDate().isAfter(au);
    }

    private static Chirurgie copie(Chirurgie chirurgie) {
        return new Chirurgie(chirurgie.identite(), chirurgie.faits(), new Chirurgie.Enregistrement(chirurgie.saisie(),
                chirurgie.annulation(), chirurgie.revision()));
    }

    private static ChirurgieVue vue(Chirurgie ligne) {
        return new ChirurgieVue(ligne.id().valeur(), ligne.identite().patient().valeur(), ligne.faits().typeChirurgie(), Map.of(),
                ligne.faits().incisionLe(), ligne.faits().finLe(), ligne.faits().source(),
                Optional.of(ligne.saisie().par()).map(Acteur::sujet), ligne.saisie().le(),
                ligne.annulation().map(annulation -> annulation.signature().le()),
                ligne.annulation().map(Chirurgie.Annulation::motif), ligne.revision().version().numero());
    }
}
