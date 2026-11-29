package ca.vinaitsolution.vinamedic.decision.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.ChirurgieEnregistree;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ChirurgieDejaAnnulee;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Cas chirurgical surveillé (EF-28, ADR 0051) : la chirurgie d'un usager dont l'antibioprophylaxie est jugée. Les faits saisis
 * (type, incision, fin) ne changent jamais ; un cas saisi par erreur s'annule une fois, avec son motif, sur la version lue
 * (ADR 0040). Les heures sont celles de l'établissement, comme les administrations (VM-04).
 */
public final class Chirurgie {

    public static final int ANCIENNETE_MAXIMALE_JOURS = 60;
    public static final int DUREE_MAXIMALE_HEURES = 24;
    public static final int MOTIF_MAXIMAL = 500;
    public static final String SAISIE = "SAISIE";
    public static final String TYPE_INVALIDE = "decision.chirurgie.type-inconnu";
    public static final String INCISION_INVALIDE = "decision.chirurgie.incision-invalide";
    public static final String FIN_INVALIDE = "decision.chirurgie.fin-invalide";
    public static final String MOTIF_INVALIDE = "decision.chirurgie.motif-invalide";
    private static final Pattern TYPE = Pattern.compile("^[A-Za-z0-9._-]{1,40}$");

    /** Ce qui ne change jamais : le cas, son tenant et son usager. */
    public record Identite(ChirurgieId id, LocataireId locataire, PatientRef patient) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(patient, "patient");
        }
    }

    /** Faits saisis : type (code du catalogue du tenant), heures d'incision et de fin, origine ({@value #SAISIE}). */
    public record Faits(String typeChirurgie, LocalDateTime incisionLe, LocalDateTime finLe, String source) {

        public Faits {
            Objects.requireNonNull(typeChirurgie, "typeChirurgie");
            Objects.requireNonNull(incisionLe, "incisionLe");
            Objects.requireNonNull(finLe, "finLe");
            Objects.requireNonNull(source, "source");
        }
    }

    /** Annulation d'un cas saisi par erreur : qui, quand, pourquoi. */
    public record Annulation(Signature signature, String motif) {

        public Annulation {
            Objects.requireNonNull(signature, "signature");
            Objects.requireNonNull(motif, "motif");
        }
    }

    /** Ce que la base connaît d'un cas enregistré : saisie, annulation éventuelle, révision. */
    public record Enregistrement(Signature saisie, Optional<Annulation> annulation, Revision revision) {

        public Enregistrement {
            Objects.requireNonNull(saisie, "saisie");
            Objects.requireNonNull(annulation, "annulation");
            Objects.requireNonNull(revision, "revision");
        }
    }

    /** Circonstances d'une saisie : qui et quand, jour de l'horloge, types de chirurgie en vigueur du tenant. */
    public record Saisie(Signature signature, LocalDate aujourdhui, List<String> typesEnVigueur) {

        public Saisie {
            Objects.requireNonNull(signature, "signature");
            Objects.requireNonNull(aujourdhui, "aujourdhui");
            typesEnVigueur = List.copyOf(typesEnVigueur);
        }
    }

    private final Identite identite;
    private final Faits faits;
    private final Signature saisie;
    private Optional<Annulation> annulation;
    private Revision revision;
    private final VersionAgregat versionChargee;

    /** Reconstitution d'un cas enregistré, à sa révision. */
    public Chirurgie(Identite identite, Faits faits, Enregistrement enregistrement) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.faits = Objects.requireNonNull(faits, "faits");
        this.saisie = enregistrement.saisie();
        this.annulation = enregistrement.annulation();
        this.revision = enregistrement.revision();
        this.versionChargee = revision.version();
    }

    /**
     * Saisie d'un cas : type des types en vigueur du tenant, incision d'au plus {@value #ANCIENNETE_MAXIMALE_JOURS}
     * jours et pas après aujourd'hui, fin après l'incision, au plus {@value #DUREE_MAXIMALE_HEURES} h plus tard et pas après
     * aujourd'hui.
     *
     * @throws ValidationEchouee portant chaque champ en erreur
     */
    public static Chirurgie saisir(Identite identite, Faits faits, Saisie saisie) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        verifierType(faits, saisie, erreurs);
        verifierIncision(faits, saisie.aujourdhui(), erreurs);
        verifierFin(faits, saisie.aujourdhui(), erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        Signature signature = saisie.signature();
        return new Chirurgie(identite, faits, new Enregistrement(signature, Optional.empty(),
                Revision.initiale(signature.par(), signature.le())));
    }

    private static void verifierType(Faits faits, Saisie saisie, List<ErreurChamp> erreurs) {
        if (!TYPE.matcher(faits.typeChirurgie()).matches() || !saisie.typesEnVigueur().contains(faits.typeChirurgie())) {
            erreurs.add(new ErreurChamp("typeChirurgie", TYPE_INVALIDE));
        }
    }

    private static void verifierIncision(Faits faits, LocalDate aujourdhui, List<ErreurChamp> erreurs) {
        LocalDate incision = faits.incisionLe().toLocalDate();
        if (incision.isAfter(aujourdhui) || incision.isBefore(aujourdhui.minusDays(ANCIENNETE_MAXIMALE_JOURS))) {
            erreurs.add(new ErreurChamp("incisionLe", INCISION_INVALIDE));
        }
    }

    private static void verifierFin(Faits faits, LocalDate aujourdhui, List<ErreurChamp> erreurs) {
        if (!faits.finLe().isAfter(faits.incisionLe()) || faits.finLe().isAfter(faits.incisionLe().plusHours(DUREE_MAXIMALE_HEURES))
                || faits.finLe().toLocalDate().isAfter(aujourdhui)) {
            erreurs.add(new ErreurChamp("finLe", FIN_INVALIDE));
        }
    }

    /**
     * Annule le cas, avec son motif (1 à {@value #MOTIF_MAXIMAL} caractères), sur la version lue.
     *
     * @throws ChirurgieDejaAnnulee si le cas l'est déjà
     */
    public void annuler(String motif, Modification modification) {
        if (motif == null || motif.isBlank() || motif.length() > MOTIF_MAXIMAL) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_INVALIDE);
        }
        if (annulation.isPresent()) {
            throw new ChirurgieDejaAnnulee();
        }
        revision = revision.succeder(modification);
        annulation = Optional.of(new Annulation(new Signature(modification.auteur(), modification.le()), motif.strip()));
    }

    /** Événement de la saisie ou de l'annulation, en types neutres : le dépistage réévalue l'usager. */
    public ChirurgieEnregistree evenement(Instant le) {
        String raison = annulation.isPresent() ? ChirurgieEnregistree.ANNULEE : ChirurgieEnregistree.SAISIE;
        return new ChirurgieEnregistree(identite.locataire(), identite.id().valeur(), identite.patient().valeur(),
                faits.incisionLe().toLocalDate(), raison, le);
    }

    /** La chirurgie telle que le dépistage la juge. */
    public ActeChirurgical acte() {
        return new ActeChirurgical(identite.id(), faits.typeChirurgie(), faits.incisionLe(), faits.finLe());
    }

    public Identite identite() {
        return identite;
    }

    public ChirurgieId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public Faits faits() {
        return faits;
    }

    public Signature saisie() {
        return saisie;
    }

    public Optional<Annulation> annulation() {
        return annulation;
    }

    public Revision revision() {
        return revision;
    }

    /** Version à la reconstitution : l'annulation s'écrit conditionnellement à celle-ci (ADR 0040). */
    public VersionAgregat versionChargee() {
        return versionChargee;
    }
}
