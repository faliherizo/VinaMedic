package ca.vinaitsolution.vinamedic.pharmacie.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddDejaDefinie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DejaSousSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HorsSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Abreviation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAtc;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Antimicrobien du référentiel du tenant (VM-01). Invariants : le code ne change jamais ; une DDD par voie et par date d'effet,
 * jamais effacée (la valeur en vigueur à une date se calcule, EF-19) ; les périodes de surveillance se suivent sans se chevaucher
 * et ne s'effacent pas (une molécule retirée cesse d'être surveillée à sa date de retrait, EF-24).
 */
public final class Antimicrobien {

    public static final String DATE_REQUISE = "commun.validation.requis";
    public static final String DATE_SURVEILLANCE_INVALIDE = "pharmacie.surveillance.date-invalide";
    private static final String CHAMP_DATE = "effetDu";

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

    private final Identite identite;
    private Description description;
    private final List<DddReference> ddd;
    private final List<PeriodeSurveillance> surveillances;

    /** Reconstitution d'un antimicrobien enregistré ; les périodes sont dans l'ordre chronologique. */
    public Antimicrobien(Identite identite, Description description, List<DddReference> ddd,
                         List<PeriodeSurveillance> surveillances) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.description = Objects.requireNonNull(description, "description");
        this.ddd = new ArrayList<>(ddd);
        this.surveillances = new ArrayList<>(surveillances);
        this.surveillances.sort(Comparator.comparing(PeriodeSurveillance::debut));
    }

    /** Nouvel antimicrobien : aucune DDD, jamais encore sous surveillance. */
    public static Antimicrobien nouveau(Identite identite, Description description) {
        return new Antimicrobien(identite, description, List.of(), List.of());
    }

    public void decrire(Description nouvelle) {
        description = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    /** Ajoute une DDD datée ; les précédentes restent en vigueur pour les dates qui les précèdent. */
    public void definirDdd(DddReference nouvelle) {
        if (ddd.stream().anyMatch(nouvelle::memeEcheanceQue)) {
            throw new DddDejaDefinie();
        }
        ddd.add(nouvelle);
    }

    /** DDD de la voie en vigueur ce jour-là : celle de date d'effet la plus récente qui ne le dépasse pas. */
    public Optional<DddReference> dddEnVigueurLe(VoieAdministration voie, LocalDate jour) {
        return ddd.stream().filter(reference -> reference.voie().equals(voie) && reference.estApplicableLe(jour))
                .max(Comparator.comparing(DddReference::effetDu));
    }

    /** DDD en vigueur ce jour-là, une par voie, triées par voie. */
    public List<DddReference> dddEnVigueurLe(LocalDate jour) {
        return ddd.stream().map(DddReference::voie).distinct().sorted(Comparator.comparing(VoieAdministration::code))
                .flatMap(voie -> dddEnVigueurLe(voie, jour).stream()).toList();
    }

    /** Ouvre une période de surveillance ; refusée si une période est en cours ou si elle précéderait la fin de la dernière. */
    public void placerSousSurveillance(LocalDate debut) {
        exigerDate(debut);
        Optional<PeriodeSurveillance> derniere = derniere();
        if (derniere.filter(PeriodeSurveillance::estEnCours).isPresent()) {
            throw new DejaSousSurveillance();
        }
        if (derniere.flatMap(PeriodeSurveillance::fin).filter(debut::isBefore).isPresent()) {
            throw ValidationEchouee.surLeChamp(CHAMP_DATE, DATE_SURVEILLANCE_INVALIDE);
        }
        surveillances.add(PeriodeSurveillance.ouverteLe(debut));
    }

    /** Clôt la période en cours à cette date (exclue) : la molécule cesse d'être surveillée ce jour-là. */
    public void retirerDeLaSurveillance(LocalDate fin) {
        exigerDate(fin);
        PeriodeSurveillance enCours = derniere().filter(PeriodeSurveillance::estEnCours).orElseThrow(HorsSurveillance::new);
        if (fin.isBefore(enCours.debut())) {
            throw ValidationEchouee.surLeChamp(CHAMP_DATE, DATE_SURVEILLANCE_INVALIDE);
        }
        surveillances.set(surveillances.size() - 1, enCours.closeLe(fin));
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

    public Description description() {
        return description;
    }

    /** Toutes les DDD définies, dans l'ordre de leur définition. */
    public List<DddReference> ddd() {
        return List.copyOf(ddd);
    }

    /** Toutes les périodes de surveillance, dans l'ordre chronologique. */
    public List<PeriodeSurveillance> surveillances() {
        return List.copyOf(surveillances);
    }

    private Optional<PeriodeSurveillance> derniere() {
        return surveillances.isEmpty() ? Optional.empty() : Optional.of(surveillances.getLast());
    }

    private static void exigerDate(LocalDate date) {
        if (date == null) {
            throw ValidationEchouee.surLeChamp(CHAMP_DATE, DATE_REQUISE);
        }
    }
}
