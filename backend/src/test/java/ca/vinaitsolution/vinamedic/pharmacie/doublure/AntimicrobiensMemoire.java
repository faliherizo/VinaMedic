package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.RepriseLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.RepriseVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddDejaDefinie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DejaSousSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HorsSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Doublure en mémoire des ports de la pharmacie ; mêmes contrats que les adaptateurs (AntimicrobienRepositoryContrat,
 * ReferentielAntimicrobiensContrat, RepriseReferentielContrat) : verrou optimiste commun (ModificationConcurrente, +1 par écriture), historique en ajout seul, lectures triées comme en SQL.
 */
public final class AntimicrobiensMemoire implements AntimicrobienRepository, AntimicrobienLecture, ReferentielAntimicrobiens,
        RepriseLecture {

    private static final Comparator<DddReference> ORDRE_DDD = Comparator.comparing((DddReference ddd) -> ddd.voie().code())
            .thenComparing(DddReference::effetDu);

    private final Map<AntimicrobienId, Antimicrobien> antimicrobiens = new HashMap<>();
    private final Map<AntimicrobienId, List<Reprise>> reprises = new HashMap<>();

    @Override
    public void ajouter(Antimicrobien antimicrobien) {
        if (du(antimicrobien.locataire()).anyMatch(existant -> existant.identite().code().equals(antimicrobien.identite().code()))) {
            throw new CodeAntimicrobienDejaUtilise();
        }
        antimicrobiens.put(antimicrobien.id(), copie(antimicrobien));
    }

    @Override
    public void decrire(Antimicrobien antimicrobien, VersionAgregat versionLue) {
        Antimicrobien courant = verifier(antimicrobien, versionLue);
        antimicrobiens.put(antimicrobien.id(), new Antimicrobien(courant.identite(), antimicrobien.description(),
                courant.historique(), antimicrobien.revision()));
    }

    @Override
    public void ajouterDdd(Antimicrobien antimicrobien, VersionAgregat versionLue, DddReference ddd) {
        Antimicrobien courant = verifier(antimicrobien, versionLue);
        if (courant.historique().ddd().stream().anyMatch(ddd::memeEcheanceQue)) {
            throw new DddDejaDefinie();
        }
        List<DddReference> historique = new ArrayList<>(courant.historique().ddd());
        historique.add(ddd);
        enregistrer(courant, new Antimicrobien.Historique(historique, courant.historique().surveillances()), antimicrobien.revision());
    }

    @Override
    public void ouvrirSurveillance(Antimicrobien antimicrobien, VersionAgregat versionLue, PeriodeSurveillance ouverte) {
        Antimicrobien courant = verifier(antimicrobien, versionLue);
        if (courant.historique().surveillances().stream().anyMatch(PeriodeSurveillance::estEnCours)) {
            throw new DejaSousSurveillance();
        }
        List<PeriodeSurveillance> periodes = new ArrayList<>(courant.historique().surveillances());
        periodes.add(ouverte);
        enregistrer(courant, new Antimicrobien.Historique(courant.historique().ddd(), periodes), antimicrobien.revision());
    }

    @Override
    public void cloreSurveillance(Antimicrobien antimicrobien, VersionAgregat versionLue, PeriodeSurveillance close) {
        Antimicrobien courant = verifier(antimicrobien, versionLue);
        List<PeriodeSurveillance> periodes = courant.historique().surveillances();
        if (periodes.stream().noneMatch(PeriodeSurveillance::estEnCours)) {
            throw new HorsSurveillance();
        }
        enregistrer(courant, new Antimicrobien.Historique(courant.historique().ddd(), periodes.stream()
                .map(periode -> periode.estEnCours() ? periode.closeLe(close.fin().orElseThrow()) : periode).toList()),
                antimicrobien.revision());
    }

    /** Comme l'adaptateur : sur la version lue, l'entrée au journal (la plus récente d'abord) et l'historique réparé ensemble. */
    @Override
    public void reprendre(Antimicrobien antimicrobien, VersionAgregat versionLue, Reprise reprise) {
        Antimicrobien courant = verifier(antimicrobien, versionLue);
        reprises.computeIfAbsent(courant.id(), id -> new ArrayList<>()).addFirst(reprise);
        enregistrer(courant, antimicrobien.historique(), antimicrobien.revision());
    }

    @Override
    public Optional<Page<RepriseVue>> lister(LocataireId locataire, AntimicrobienId id, Pagination pagination) {
        return parId(locataire, id).map(antimicrobien -> {
            List<Reprise> journal = reprises.getOrDefault(id, List.of());
            return new Page<>(journal.stream().skip(pagination.decalage()).limit(pagination.taille())
                    .map(AntimicrobiensMemoire::vue).toList(), pagination.page(), pagination.taille(), journal.size());
        });
    }

    private static RepriseVue vue(Reprise reprise) {
        return new RepriseVue(reprise.nature().name(), reprise.echeance().voie().map(VoieAdministration::code),
                reprise.echeance().date(), new RepriseVue.Changement(reprise.changement().avant().map(AntimicrobiensMemoire::ddd),
                reprise.changement().apres().map(AntimicrobiensMemoire::ddd), reprise.changement().finAvant()),
                new RepriseVue.Trace(reprise.trace().motif().valeur(), Optional.of(reprise.trace().auteur().sujet()),
                        reprise.trace().le()));
    }

    @Override
    public Optional<Antimicrobien> parId(LocataireId locataire, AntimicrobienId id) {
        return Optional.ofNullable(antimicrobiens.get(id)).filter(antimicrobien -> antimicrobien.locataire().equals(locataire))
                .map(AntimicrobiensMemoire::copie);
    }

    @Override
    public Optional<Antimicrobien> parCode(LocataireId locataire, CodeAntimicrobien code) {
        return du(locataire).filter(antimicrobien -> antimicrobien.identite().code().equals(code)).findFirst()
                .map(AntimicrobiensMemoire::copie);
    }

    @Override
    public Page<AntimicrobienVue> lister(LocataireId locataire, LocalDate reference, Pagination pagination) {
        List<Antimicrobien> tries = du(locataire).sorted(Comparator.comparing(antimicrobien -> antimicrobien.identite().code()
                .valeur())).toList();
        return new Page<>(tries.stream().skip(pagination.decalage()).limit(pagination.taille())
                .map(antimicrobien -> vue(antimicrobien, reference)).toList(), pagination.page(), pagination.taille(), tries.size());
    }

    @Override
    public Optional<AntimicrobienPublieVue> parCode(LocataireId locataire, String code) {
        return charger(locataire, code).map(AntimicrobiensMemoire::publie);
    }

    @Override
    public Optional<AntimicrobienVue> lire(LocataireId locataire, AntimicrobienId id, LocalDate reference) {
        return parId(locataire, id).map(antimicrobien -> vue(antimicrobien, reference));
    }

    @Override
    public Optional<DddVue> dddEnVigueur(LocataireId locataire, String code, String voie, LocalDate jour) {
        return VoieAdministration.estValide(voie) ? charger(locataire, code)
                .flatMap(antimicrobien -> antimicrobien.dddEnVigueurLe(new VoieAdministration(voie), jour))
                .map(AntimicrobiensMemoire::ddd) : Optional.empty();
    }

    @Override
    public boolean estSousSurveillance(LocataireId locataire, String code, LocalDate jour) {
        return charger(locataire, code).map(antimicrobien -> antimicrobien.estSousSurveillanceLe(jour)).orElse(false);
    }

    private Optional<Antimicrobien> charger(LocataireId locataire, String code) {
        return CodeAntimicrobien.estValide(code) ? parCode(locataire, new CodeAntimicrobien(code)) : Optional.empty();
    }

    /** Comme l'écriture conditionnelle de l'adaptateur : introuvable, ou version lue dépassée nommant l'auteur courant. */
    private Antimicrobien verifier(Antimicrobien antimicrobien, VersionAgregat versionLue) {
        Antimicrobien courant = parId(antimicrobien.locataire(), antimicrobien.id()).orElseThrow(AntimicrobienIntrouvable::new);
        if (!courant.revision().version().equals(versionLue)) {
            throw courant.revision().concurrente();
        }
        return courant;
    }

    private void enregistrer(Antimicrobien courant, Antimicrobien.Historique historique, Revision revision) {
        antimicrobiens.put(courant.id(), new Antimicrobien(courant.identite(), courant.description(), historique, revision));
    }

    /** Copie : modifier l'agrégat lu ne touche pas la doublure avant l'écriture (comme une relecture en base). */
    private static Antimicrobien copie(Antimicrobien source) {
        return new Antimicrobien(source.identite(), source.description(), source.historique(), source.revision());
    }

    private Stream<Antimicrobien> du(LocataireId locataire) {
        return antimicrobiens.values().stream().filter(antimicrobien -> antimicrobien.locataire().equals(locataire));
    }

    private static AntimicrobienVue vue(Antimicrobien antimicrobien, LocalDate reference) {
        AntimicrobienPublieVue publie = publie(antimicrobien);
        List<DddReference> historique = antimicrobien.historique().ddd().stream().sorted(ORDRE_DDD).toList();
        List<DddVue> enVigueur = historique.stream().map(DddReference::voie).distinct()
                .flatMap(voie -> antimicrobien.dddEnVigueurLe(voie, reference).stream()).map(AntimicrobiensMemoire::ddd).toList();
        return new AntimicrobienVue(publie.id(), publie.code(), publie.libelles(), publie.abreviation(), publie.codeAtc(),
                publie.classeAtc(), new AntimicrobienVue.Etat(antimicrobien.estSousSurveillanceLe(reference), enVigueur,
                historique.stream().map(AntimicrobiensMemoire::ddd).toList(), antimicrobien.historique().surveillances().stream()
                .map(periode -> new PeriodeSurveillanceVue(periode.debut(), periode.fin())).toList()),
                antimicrobien.revision().version().numero());
    }

    private static AntimicrobienPublieVue publie(Antimicrobien antimicrobien) {
        Antimicrobien.Description description = antimicrobien.description();
        return new AntimicrobienPublieVue(antimicrobien.id().valeur(), antimicrobien.identite().code().valeur(),
                description.libelles().parLangue(), description.abreviation().valeur(), description.codeAtc().valeur(),
                description.codeAtc().classe());
    }

    private static DddVue ddd(DddReference reference) {
        return new DddVue(reference.voie().code(), reference.quantite().valeur(), reference.unite().code(), reference.effetDu());
    }
}
