package ca.vinaitsolution.vinamedic.pharmacie.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddDejaDefinie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DejaSousSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HorsSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.RepriseImpossible;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Abreviation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CirconstancesReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAtc;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DateEffet;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.NatureReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Antimicrobien du référentiel du tenant (VM-01). Invariants : le code ne change jamais ; une DDD par voie et par date d'effet,
 * jamais effacée ni modifiée (la valeur en vigueur à une date se calcule, EF-19) ; les périodes de surveillance se suivent sans
 * se chevaucher, ne s'effacent pas, et une période close a une fin postérieure à son début (EF-24). Aucune saisie ne prend effet
 * avant aujourd'hui (ADR 0041), sauf les trois reprises motivées de l'ADR 0057 : annuler une DDD future, corriger une DDD en
 * vigueur, annuler un retrait programmé. Toute écriture fait succéder la révision (ADR 0040) : préparée sur une version dépassée, elle est
 * refusée par {@link ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente}.
 */
public final class Antimicrobien {

    public static final String CHEVAUCHEMENT = "pharmacie.surveillance.chevauchement";
    public static final String FIN_AVANT_DEBUT = "pharmacie.surveillance.fin-avant-debut";

    /** Ce qui ne change jamais : l'antimicrobien, son tenant et son code local. */
    public record Identite(AntimicrobienId id, LocataireId locataire, CodeAntimicrobien code) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(code, "code");
        }
    }

    /** Ce que l'établissement nomme et corrige : libellés, abréviation locale, code ATC (EF-02). */
    public record Description(Libelles libelles, Abreviation abreviation, CodeAtc codeAtc) {

        public Description {
            Objects.requireNonNull(libelles, "libelles");
            Objects.requireNonNull(abreviation, "abreviation");
            Objects.requireNonNull(codeAtc, "codeAtc");
        }
    }

    /** Historique enregistré : DDD dans l'ordre de leur définition, périodes de surveillance dans n'importe quel ordre. */
    public record Historique(List<DddReference> ddd, List<PeriodeSurveillance> surveillances) {

        public static final Historique VIDE = new Historique(List.of(), List.of());

        public Historique {
            ddd = List.copyOf(ddd);
            surveillances = List.copyOf(surveillances);
        }
    }

    private final Identite identite;
    private Description description;
    private Revision revision;
    private final List<DddReference> ddd;
    private final List<PeriodeSurveillance> surveillances;

    /** Reconstitution d'un antimicrobien enregistré, à sa révision courante. */
    public Antimicrobien(Identite identite, Description description, Historique historique, Revision revision) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.description = Objects.requireNonNull(description, "description");
        this.revision = Objects.requireNonNull(revision, "revision");
        this.ddd = new ArrayList<>(historique.ddd());
        this.surveillances = new ArrayList<>(historique.surveillances());
        this.surveillances.sort(Comparator.comparing(PeriodeSurveillance::debut));
    }

    /** Nouvel antimicrobien : aucune DDD, jamais encore sous surveillance, à sa révision initiale. */
    public static Antimicrobien nouveau(Identite identite, Description description, Revision initiale) {
        return new Antimicrobien(identite, description, Historique.VIDE, initiale);
    }

    /** Nouvelle description, sur la version lue seulement. */
    public void decrire(Description nouvelle, Modification modification) {
        Objects.requireNonNull(nouvelle, "nouvelle");
        revision = revision.succeder(modification);
        description = nouvelle;
    }

    /** Ajoute une DDD datée d'aujourd'hui au plus tôt ; les précédentes restent en vigueur pour les dates qui les précèdent. */
    public void definirDdd(DddReference nouvelle, LocalDate aujourdhui, Modification modification) {
        DateEffet.auPlusTotLe(nouvelle.effetDu(), aujourdhui);
        if (ddd.stream().anyMatch(nouvelle::memeEcheanceQue)) {
            throw new DddDejaDefinie();
        }
        revision = revision.succeder(modification);
        ddd.add(nouvelle);
    }

    /** DDD de la voie en vigueur ce jour-là : celle de date d'effet la plus récente qui ne le dépasse pas. */
    public Optional<DddReference> dddEnVigueurLe(VoieAdministration voie, LocalDate jour) {
        return ddd.stream().filter(reference -> reference.voie().equals(voie) && reference.estApplicableLe(jour))
                .max(Comparator.comparing(DddReference::effetDu));
    }

    /**
     * Ouvre une période de surveillance et la rend ; refusée si une période est en cours, si elle commencerait avant la fin de la
     * dernière ou avant aujourd'hui.
     */
    public PeriodeSurveillance placerSousSurveillance(LocalDate debut, LocalDate aujourdhui, Modification modification) {
        DateEffet.auPlusTotLe(debut, aujourdhui);
        Optional<PeriodeSurveillance> derniere = derniere();
        if (derniere.filter(PeriodeSurveillance::estEnCours).isPresent()) {
            throw new DejaSousSurveillance();
        }
        if (derniere.flatMap(PeriodeSurveillance::fin).filter(debut::isBefore).isPresent()) {
            throw ValidationEchouee.surLeChamp(DateEffet.CHAMP, CHEVAUCHEMENT);
        }
        revision = revision.succeder(modification);
        PeriodeSurveillance ouverte = PeriodeSurveillance.ouverteLe(debut);
        surveillances.add(ouverte);
        return ouverte;
    }

    /**
     * Clôt la période en cours à cette date (exclue), postérieure à son début et au plus tôt aujourd'hui : la molécule cesse
     * d'être surveillée ce jour-là. Rend la période close.
     */
    public PeriodeSurveillance retirerDeLaSurveillance(LocalDate fin, LocalDate aujourdhui, Modification modification) {
        DateEffet.auPlusTotLe(fin, aujourdhui);
        PeriodeSurveillance enCours = derniere().filter(PeriodeSurveillance::estEnCours).orElseThrow(HorsSurveillance::new);
        if (!fin.isAfter(enCours.debut())) {
            throw ValidationEchouee.surLeChamp(DateEffet.CHAMP, FIN_AVANT_DEBUT);
        }
        revision = revision.succeder(modification);
        PeriodeSurveillance close = enCours.closeLe(fin);
        surveillances.set(surveillances.size() - 1, close);
        return close;
    }

    /**
     * Annule une DDD qui n'a pas encore pris effet (ADR 0057) : elle quitte l'historique et la même échéance redevient libre. Une
     * DDD déjà en vigueur ne s'annule pas : elle se corrige.
     */
    public Reprise annulerDdd(Reprise.Echeance echeance, CirconstancesReprise circonstances) {
        DddReference annulee = dddDe(echeance);
        if (annulee.estApplicableLe(circonstances.aujourdhui())) {
            throw RepriseImpossible.dejaEnVigueur();
        }
        revision = revision.succeder(circonstances.modification());
        ddd.remove(annulee);
        return reprise(NatureReprise.ANNULATION_DDD, echeance, new Reprise.Changement(Optional.of(annulee), Optional.empty(),
                Optional.empty()), circonstances);
    }

    /**
     * Corrige la quantité et l'unité d'une DDD déjà en vigueur, même voie, même date d'effet (ADR 0057) ; une DDD future ne se
     * corrige pas : elle s'annule puis se redéfinit.
     */
    public Reprise corrigerDdd(DddReference corrigee, CirconstancesReprise circonstances) {
        Reprise.Echeance echeance = new Reprise.Echeance(Optional.of(corrigee.voie()), corrigee.effetDu());
        DddReference avant = dddDe(echeance);
        if (!avant.estApplicableLe(circonstances.aujourdhui())) {
            throw RepriseImpossible.pasEncoreEnVigueur();
        }
        revision = revision.succeder(circonstances.modification());
        ddd.set(ddd.indexOf(avant), corrigee);
        return reprise(NatureReprise.CORRECTION_DDD, echeance, new Reprise.Changement(Optional.of(avant), Optional.of(corrigee),
                Optional.empty()), circonstances);
    }

    /**
     * Annule le retrait programmé de la dernière période (fin postérieure à aujourd'hui) : elle redevient en cours (ADR 0057). Un
     * retrait déjà effectif ne s'annule pas : une nouvelle mise sous surveillance le suit.
     */
    public Reprise annulerRetrait(CirconstancesReprise circonstances) {
        PeriodeSurveillance programmee = derniere().filter(periode -> periode.fin().filter(fin -> fin.isAfter(
                circonstances.aujourdhui())).isPresent()).orElseThrow(RepriseImpossible::aucunRetraitProgramme);
        revision = revision.succeder(circonstances.modification());
        surveillances.set(surveillances.size() - 1, PeriodeSurveillance.ouverteLe(programmee.debut()));
        return reprise(NatureReprise.ANNULATION_RETRAIT, new Reprise.Echeance(Optional.empty(), programmee.debut()),
                new Reprise.Changement(Optional.empty(), Optional.empty(), programmee.fin()), circonstances);
    }

    private DddReference dddDe(Reprise.Echeance echeance) {
        return ddd.stream().filter(reference -> echeance.voie().filter(reference.voie()::equals).isPresent()
                && reference.effetDu().equals(echeance.date())).findFirst().orElseThrow(DddIntrouvable::new);
    }

    private static Reprise reprise(NatureReprise nature, Reprise.Echeance echeance, Reprise.Changement changement,
                                   CirconstancesReprise circonstances) {
        return new Reprise(nature, echeance, changement, new Reprise.Trace(circonstances.motif(),
                circonstances.modification().auteur(), circonstances.modification().le()));
    }

    public boolean estSousSurveillanceLe(LocalDate jour) {
        return surveillances.stream().anyMatch(periode -> periode.contient(jour));
    }

    public Identite identite() {
        return identite;
    }

    public AntimicrobienId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    /** Version courante, son auteur et son instant. */
    public Revision revision() {
        return revision;
    }

    public Description description() {
        return description;
    }

    /** DDD et périodes de surveillance, dans l'ordre de définition des DDD et l'ordre chronologique des périodes. */
    public Historique historique() {
        return new Historique(ddd, surveillances);
    }

    private Optional<PeriodeSurveillance> derniere() {
        return surveillances.isEmpty() ? Optional.empty() : Optional.of(surveillances.getLast());
    }
}
