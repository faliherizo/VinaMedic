package ca.vinaitsolution.vinamedic.suivi.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;

import java.util.Objects;

/**
 * Liste de travail du tenant (VM-09, EF-09) : un nom et une portée fixée à la création (unité, spécialité ou personnelle). Ses
 * membres ne sont pas copiés : ils se composent à la lecture (ADR 0051). Immuable ; chaque modification rend la révision suivante
 * (ADR 0040).
 */
public record ListeTravail(ListeTravailId id, LocataireId locataire, NomListe nom, PorteeListe portee, Revision revision) {

    /** Plafond de listes par tenant : borne la liste des listes (ADR 0051). */
    public static final int MAXIMUM_PAR_TENANT = 200;

    public ListeTravail {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(revision, "revision");
    }

    public static ListeTravail creer(Identite identite, NomListe nom, PorteeListe portee, ActionDatee creation) {
        return new ListeTravail(identite.id(), identite.locataire(), nom, portee, Revision.initiale(creation.auteur(), creation.le()));
    }

    /** @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente si la version lue n'est plus courante */
    public ListeTravail renommer(NomListe nouveau, Modification modification) {
        return new ListeTravail(id, locataire, nouveau, portee, revision.succeder(modification));
    }

    /** Identité d'une liste : son identifiant dans le tenant. */
    public record Identite(ListeTravailId id, LocataireId locataire) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
        }
    }
}
