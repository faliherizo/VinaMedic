package ca.vinaitsolution.vinamedic.decision.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ApprobationParLAuteur;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.BrouillonEnCours;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.DateEffetDepassee;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VersionIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VersionNonBrouillon;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VersionsEpuisees;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CodeRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TexteBilingue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Règle de dépistage du tenant (EF-10, EF-19, EF-23) : un code immuable, un nom, et des versions ajoutées sans jamais être
 * modifiées (ADR 0041). Une version est rédigée en brouillon (un seul à la fois), puis approuvée par une autre personne que son
 * auteur ou refusée ; elle s'applique à partir de sa date d'effet, jamais antérieure à aujourd'hui. Toute écriture fait succéder
 * la révision (ADR 0040).
 */
public final class RegleDepistage {

    public static final int VERSIONS_MAXIMUM = 100;
    public static final String DATE_EFFET_PASSEE = "decision.regle.date-effet-passee";
    public static final String MOTIF_INVALIDE = "decision.regle.motif-invalide";
    public static final int MOTIF_MAXIMAL = 500;
    public static final int LIBELLE_MAXIMAL = 120;

    /** Ce qui ne change jamais : la règle, son tenant, son code. */
    public record Identite(RegleId id, LocataireId locataire, CodeRegle code) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(code, "code");
        }
    }

    private final Identite identite;
    private final TexteBilingue libelles;
    private final List<VersionRegle> versions;
    private Revision revision;

    /** Reconstitution d'une règle enregistrée, avec ses versions dans n'importe quel ordre. */
    public RegleDepistage(Identite identite, TexteBilingue libelles, List<VersionRegle> versions, Revision revision) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.libelles = Objects.requireNonNull(libelles, "libelles");
        this.revision = Objects.requireNonNull(revision, "revision");
        this.versions = new ArrayList<>(versions);
        this.versions.sort(Comparator.comparingInt(VersionRegle::numero));
    }

    /** Premier brouillon d'une nouvelle règle : son contenu, sa rédaction, et le jour où elle est rédigée. */
    public record PremierBrouillon(ContenuRegle contenu, Signature redaction, LocalDate aujourdhui) {

        public PremierBrouillon {
            Objects.requireNonNull(contenu, "contenu");
            Objects.requireNonNull(redaction, "redaction");
            Objects.requireNonNull(aujourdhui, "aujourdhui");
        }
    }

    /** Nouvelle règle et son premier brouillon, rédigés par la même personne, à la révision initiale. */
    public static RegleDepistage nouvelle(Identite identite, TexteBilingue libelles, PremierBrouillon brouillon) {
        verifierDateEffet(brouillon.contenu(), brouillon.aujourdhui());
        Signature redaction = brouillon.redaction();
        return new RegleDepistage(identite, libelles, List.of(VersionRegle.brouillon(1, brouillon.contenu(), redaction)),
                Revision.initiale(redaction.par(), redaction.le()));
    }

    /** Ajoute un brouillon, sur la version lue ; refusé si un brouillon attend déjà sa décision. */
    public VersionRegle rediger(ContenuRegle contenu, LocalDate aujourdhui, Modification modification) {
        verifierDateEffet(contenu, aujourdhui);
        if (versions.stream().anyMatch(VersionRegle::estBrouillon)) {
            throw new BrouillonEnCours();
        }
        if (versions.size() >= VERSIONS_MAXIMUM) {
            throw new VersionsEpuisees();
        }
        revision = revision.succeder(modification);
        VersionRegle brouillon = VersionRegle.brouillon(versions.size() + 1, contenu,
                new Signature(modification.auteur(), modification.le()));
        versions.add(brouillon);
        return brouillon;
    }

    /** Approuve le brouillon {@code numero} : par une autre personne que son auteur, et pas après sa date d'effet. */
    public VersionRegle approuver(int numero, LocalDate aujourdhui, Modification modification) {
        VersionRegle brouillon = brouillon(numero);
        if (brouillon.redaction().par().equals(modification.auteur())) {
            throw new ApprobationParLAuteur();
        }
        if (brouillon.contenu().effetDu().isBefore(aujourdhui)) {
            throw new DateEffetDepassee();
        }
        return decider(brouillon.approuvee(new Signature(modification.auteur(), modification.le())), modification);
    }

    /** Refuse le brouillon {@code numero}, motif obligatoire (1 à {@value #MOTIF_MAXIMAL} caractères). */
    public VersionRegle refuser(int numero, String motif, Modification modification) {
        if (motif == null || motif.isBlank() || motif.length() > MOTIF_MAXIMAL) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_INVALIDE);
        }
        VersionRegle brouillon = brouillon(numero);
        return decider(brouillon.refusee(new Signature(modification.auteur(), modification.le()), motif.strip()), modification);
    }

    /** Version qui s'applique ce jour-là : la plus récente approuvée d'effet au plus tard ce jour, pourvu qu'elle soit active. */
    public Optional<VersionRegle> versionEnVigueurLe(LocalDate jour) {
        return versions.stream().filter(version -> version.estApplicableLe(jour))
                .max(Comparator.comparing((VersionRegle version) -> version.contenu().effetDu())
                        .thenComparingInt(VersionRegle::numero))
                .filter(version -> version.contenu().estActive());
    }

    public VersionRegle version(int numero) {
        return versions.stream().filter(version -> version.numero() == numero).findFirst().orElseThrow(VersionIntrouvable::new);
    }

    private VersionRegle brouillon(int numero) {
        VersionRegle version = version(numero);
        if (!version.estBrouillon()) {
            throw new VersionNonBrouillon();
        }
        return version;
    }

    private VersionRegle decider(VersionRegle decidee, Modification modification) {
        revision = revision.succeder(modification);
        versions.set(decidee.numero() - 1, decidee);
        return decidee;
    }

    private static void verifierDateEffet(ContenuRegle contenu, LocalDate aujourdhui) {
        if (contenu.effetDu().isBefore(aujourdhui)) {
            throw ValidationEchouee.surLeChamp("effetDu", DATE_EFFET_PASSEE);
        }
    }

    public Identite identite() {
        return identite;
    }

    public RegleId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public TexteBilingue libelles() {
        return libelles;
    }

    public List<VersionRegle> versions() {
        return List.copyOf(versions);
    }

    public Revision revision() {
        return revision;
    }
}
