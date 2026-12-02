package ca.vinaitsolution.vinamedic.intervention.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleInactif;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ContenuNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CorpsModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DonneesRendu;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.LibellesModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;

import java.time.Instant;
import java.util.Objects;

/**
 * Modèle de note évolutive du tenant (EF-14) : code stable, libellés, type de document imprimé avec son code à barres (EF-16), corps
 * préétabli portant les suggestions d'antibiogouvernance. Modifiable par version lue (ADR 0040) ; un modèle désactivé ne génère plus
 * de note, mais les notes qui en sont issues restent.
 */
public final class ModeleNote {

    public static final int MODELES_MAXIMAUX = 200;

    /** Ce qui ne change jamais : le modèle, son tenant et son code. */
    public record Identite(ModeleNoteId id, LocataireId locataire, CodeModele code) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(code, "code");
        }
    }

    /** Ce que le tenant règle : libellés, type de document, corps et activation. */
    public record Definition(LibellesModele libelles, CodeValeur typeDocument, CorpsModele corps, boolean estActif) {

        public Definition {
            Objects.requireNonNull(libelles, "libelles");
            Objects.requireNonNull(typeDocument, "typeDocument");
            Objects.requireNonNull(corps, "corps");
        }
    }

    private final Identite identite;
    private final VersionAgregat versionChargee;
    private Definition definition;
    private Revision revision;

    /** Reconstitution. */
    public ModeleNote(Identite identite, Definition definition, Revision revision) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.definition = Objects.requireNonNull(definition, "definition");
        this.revision = Objects.requireNonNull(revision, "revision");
        this.versionChargee = revision.version();
    }

    public static ModeleNote creer(Identite identite, Definition definition, Acteur auteur, Instant le) {
        return new ModeleNote(identite, definition, Revision.initiale(auteur, le));
    }

    /** Nouvelle définition sur la version lue : une version dépassée est refusée (409 nommant l'auteur courant). */
    public void modifier(Definition nouvelle, Modification modification) {
        revision = revision.succeder(modification);
        definition = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    /** Contenu initial d'une note : le corps rendu avec les données de l'intervention ; refusé si le modèle est désactivé (422). */
    public ContenuNote rendre(DonneesRendu donnees) {
        if (!definition.estActif()) {
            throw new ModeleInactif();
        }
        return new ContenuNote(definition.corps().rendre(donnees.valeurs()));
    }

    public Identite identite() {
        return identite;
    }

    public Definition definition() {
        return definition;
    }

    public Revision revision() {
        return revision;
    }

    /** Version lue à la reconstitution : l'écriture conditionnelle ne réussit que si elle est encore la version enregistrée. */
    public VersionAgregat versionChargee() {
        return versionChargee;
    }
}
