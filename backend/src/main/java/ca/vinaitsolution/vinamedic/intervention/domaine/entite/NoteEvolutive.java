package ca.vinaitsolution.vinamedic.intervention.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteJournalisee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteComplete;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteDejaSignee;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ContenuNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EtatNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VerificationNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VersionNote;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Note évolutive d'une intervention (EF-14, EF-15, ADR 0054). Ses versions et ses signatures s'ajoutent sans jamais se modifier :
 * modifier après signature ajoute une version non signée (la note redevient un brouillon), la signature restant attachée à sa
 * version. Signer scelle la forme canonique {@code note|version|signataire|instant|contenu}, calculée ici.
 */
public final class NoteEvolutive {

    public static final int VERSIONS_MAXIMALES = 50;
    public static final int NOTES_PAR_INTERVENTION = 20;
    public static final String SANS_EFFET = "intervention.note.sans-effet";

    /** Ce qui ne change jamais : la note, son tenant, son intervention, son usager, son modèle et son type de document. */
    public record Identite(NoteId id, LocataireId locataire, InterventionId intervention, PatientRef patient, ModeleNoteId modele,
                           CodeValeur typeDocument) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(intervention, "intervention");
            Objects.requireNonNull(patient, "patient");
            Objects.requireNonNull(modele, "modele");
            Objects.requireNonNull(typeDocument, "typeDocument");
        }
    }

    /** Versions et signatures enregistrées. */
    public record Historique(List<VersionNote> versions, List<SignatureNote> signatures) {

        public Historique {
            versions = List.copyOf(versions);
            signatures = List.copyOf(signatures);
        }
    }

    private final Identite identite;
    private final List<VersionNote> versions;
    private final List<SignatureNote> signatures;
    private final int versionsEnregistrees;
    private final int signaturesEnregistrees;
    private final VersionAgregat versionChargee;
    private Revision revision;

    /** Reconstitution : versions de rang 1 à n, signatures dans l'ordre, révision courante. */
    public NoteEvolutive(Identite identite, Historique historique, Revision revision) {
        this(identite, historique, revision, true);
    }

    private NoteEvolutive(Identite identite, Historique historique, Revision revision, boolean estEnregistree) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.revision = Objects.requireNonNull(revision, "revision");
        if (historique.versions().isEmpty()) {
            throw new IllegalArgumentException("Note sans version");
        }
        this.versions = new ArrayList<>(historique.versions());
        this.signatures = new ArrayList<>(historique.signatures());
        this.versionsEnregistrees = estEnregistree ? versions.size() : 0;
        this.signaturesEnregistrees = estEnregistree ? signatures.size() : 0;
        this.versionChargee = revision.version();
    }

    /** Génère la note : version 1, rédigée par l'auteur à cet instant. */
    public static NoteEvolutive generer(Identite identite, ContenuNote contenu, Acteur auteur, Instant le) {
        return new NoteEvolutive(identite, new Historique(List.of(new VersionNote(1, contenu, auteur, le)), List.of()),
                Revision.initiale(auteur, le), false);
    }

    /** Version suivante, sur la version lue ; un contenu identique au courant est refusé (400). */
    public void modifier(ContenuNote contenu, Modification modification) {
        if (contenu.equals(courante().contenu())) {
            throw ValidationEchouee.surLeChamp("contenu", SANS_EFFET);
        }
        if (versions.size() >= VERSIONS_MAXIMALES) {
            throw new NoteComplete();
        }
        revision = revision.succeder(modification);
        versions.add(new VersionNote(versions.size() + 1, contenu, modification.auteur(), modification.le()));
    }

    /**
     * Forme canonique (texte, scellé en UTF-8) qu'une signature de la version courante, par ce signataire à cet instant, scelle.
     * Refusée si la version courante est déjà signée (409).
     */
    public String aSigner(Acteur signataire, Instant le) {
        if (etat() == EtatNote.SIGNEE) {
            throw new NoteDejaSignee();
        }
        return formeCanonique(courante(), signataire, le);
    }

    /** Signe la version courante avec le scellé de sa forme canonique ({@link #aSigner}), sur la version lue. */
    public void signer(Scelle scelle, Acteur signataire, Modification modification) {
        if (etat() == EtatNote.SIGNEE) {
            throw new NoteDejaSignee();
        }
        revision = revision.succeder(modification);
        signatures.add(new SignatureNote(courante().no(), signataire, modification.le(), scelle));
    }

    /**
     * Vérifie la dernière signature : {@code estIntegre} reçoit la forme canonique recalculée sur le contenu enregistré de la version
     * signée et la signature, et dit si l'empreinte et le sceau y correspondent.
     */
    public VerificationNote verifier(Predicate<Signee> estIntegre) {
        if (signatures.isEmpty()) {
            return new VerificationNote(VerificationNote.Statut.NON_SIGNEE, Optional.empty());
        }
        SignatureNote derniere = signatures.getLast();
        Signee signee = new Signee(formeCanonique(versions.get(derniere.version() - 1), derniere.signataire(), derniere.le()), derniere);
        VerificationNote.Statut statut = estIntegre.test(signee) ? VerificationNote.Statut.INTACTE : VerificationNote.Statut.ALTEREE;
        return new VerificationNote(statut, Optional.of(derniere));
    }

    /** Forme canonique (texte UTF-8) d'une version signée et sa signature, soumises à la vérification de l'empreinte et du sceau. */
    public record Signee(String formeCanonique, SignatureNote signature) {

        public Signee {
            Objects.requireNonNull(formeCanonique, "formeCanonique");
            Objects.requireNonNull(signature, "signature");
        }

        @Override
        public String toString() {
            return "Signee[version=" + signature.version() + "]";
        }
    }

    public EtatNote etat() {
        boolean estSignee = !signatures.isEmpty() && signatures.getLast().version() == courante().no();
        return estSignee ? EtatNote.SIGNEE : EtatNote.BROUILLON;
    }

    public VersionNote courante() {
        return versions.getLast();
    }

    /** Signature de la version courante, si elle est signée. */
    public Optional<SignatureNote> signatureCourante() {
        return etat() == EtatNote.SIGNEE ? Optional.of(signatures.getLast()) : Optional.empty();
    }

    /** Versions et signatures ajoutées depuis la reconstitution (toutes, pour une note générée). */
    public Historique ajouts() {
        return new Historique(versions.subList(versionsEnregistrees, versions.size()),
                signatures.subList(signaturesEnregistrees, signatures.size()));
    }

    /** Événements de la piste d'audit (EF-34) des ajouts depuis la reconstitution, en types neutres. */
    public List<NoteJournalisee> evenements() {
        Historique ajouts = ajouts();
        Stream<NoteJournalisee> redactions = ajouts.versions().stream().map(version -> journal(version.par(),
                version.no() == 1 ? NoteJournalisee.GENEREE : NoteJournalisee.MODIFIEE));
        Stream<NoteJournalisee> signees = ajouts.signatures().stream().map(signature -> journal(signature.signataire(),
                NoteJournalisee.SIGNEE));
        return Stream.concat(redactions, signees).toList();
    }

    private NoteJournalisee journal(Acteur acteur, String nature) {
        return new NoteJournalisee(identite.locataire(), acteur, identite.id().valeur(), identite.patient().valeur(), nature);
    }

    private String formeCanonique(VersionNote version, Acteur signataire, Instant le) {
        return String.join("\n", identite.id().valeur().toString(), Integer.toString(version.no()), signataire.sujet(), le.toString(),
                version.contenu().valeur());
    }

    public Identite identite() {
        return identite;
    }

    public List<VersionNote> versions() {
        return List.copyOf(versions);
    }

    public List<SignatureNote> signatures() {
        return List.copyOf(signatures);
    }

    public Revision revision() {
        return revision;
    }

    /** Version lue à la reconstitution : l'écriture conditionnelle ne réussit que si elle est encore la version enregistrée. */
    public VersionAgregat versionChargee() {
        return versionChargee;
    }
}
