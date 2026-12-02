package ca.vinaitsolution.vinamedic.rapport.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CodeModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.LibellesRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeModele;

import java.time.Instant;
import java.util.Objects;

/**
 * Rapport préconfiguré par un superutilisateur (EF-05) : critères enregistrés et période fixe ou glissante, exécutés à la demande ;
 * modifiable sur la version lue (ADR 0040).
 */
public final class ModeleRapport {

    public static final int MODELES_MAXIMAUX = 200;

    /** Ce qui ne change jamais : le modèle, son tenant, son code. */
    public record Identite(ModeleRapportId id, LocataireId locataire, CodeModeleRapport code) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(code, "code");
        }
    }

    /** Ce que le superutilisateur règle : libellés, critères et période. */
    public record Definition(LibellesRapport libelles, CriteresRapport criteres, PeriodeModele periode) {

        public Definition {
            Objects.requireNonNull(libelles, "libelles");
            Objects.requireNonNull(criteres, "criteres");
            Objects.requireNonNull(periode, "periode");
        }
    }

    private final Identite identite;
    private final VersionAgregat versionChargee;
    private Definition definition;
    private Revision revision;

    public ModeleRapport(Identite identite, Definition definition, Revision revision) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.definition = Objects.requireNonNull(definition, "definition");
        this.revision = Objects.requireNonNull(revision, "revision");
        this.versionChargee = revision.version();
    }

    public static ModeleRapport creer(Identite identite, Definition definition, Acteur auteur, Instant le) {
        return new ModeleRapport(identite, definition, Revision.initiale(auteur, le));
    }

    public void modifier(Definition nouvelle, Modification modification) {
        revision = revision.succeder(modification);
        definition = Objects.requireNonNull(nouvelle, "nouvelle");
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

    public VersionAgregat versionChargee() {
        return versionChargee;
    }
}
