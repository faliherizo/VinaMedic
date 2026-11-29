package ca.vinaitsolution.vinamedic.suivi.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.UsagerDejaInscrit;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.SaisieEntree;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.util.Objects;
import java.util.Optional;

/**
 * Ce que le pharmacien a décidé pour un usager dans une liste (EF-09) : l'ajouter, le retirer, l'annoter. Une entrée inscrite fait
 * de l'usager un membre même hors de la portée ; une entrée retirée l'écarte même s'il est dans la portée. Immuable ; une entrée
 * par liste × usager, versionnée (ADR 0040).
 */
public record EntreeListe(Cle cle, boolean estRetiree, Optional<Annotation> annotation, Revision revision) {

    /** Plafond d'entrées par liste : borne la composition (ADR 0051). */
    public static final int MAXIMUM_PAR_LISTE = 500;

    public EntreeListe {
        Objects.requireNonNull(cle, "cle");
        Objects.requireNonNull(annotation, "annotation");
        Objects.requireNonNull(revision, "revision");
    }

    public static EntreeListe inscrire(Cle cle, SaisieEntree saisie, ActionDatee creation) {
        return new EntreeListe(cle, saisie.estRetiree(), saisie.annotation(), Revision.initiale(creation.auteur(), creation.le()));
    }

    /** Annotation et retrait tels que saisis, sur la version lue. */
    public EntreeListe modifier(SaisieEntree saisie, Modification modification) {
        return new EntreeListe(cle, saisie.estRetiree(), saisie.annotation(), revision.succeder(modification));
    }

    /**
     * Réinscription d'un usager retiré (ajout depuis la fiche) : l'annotation saisie remplace la précédente, sinon celle-ci reste.
     *
     * @throws UsagerDejaInscrit si l'usager est déjà inscrit
     */
    public EntreeListe reinscrire(Optional<Annotation> nouvelle, Modification modification) {
        if (!estRetiree) {
            throw new UsagerDejaInscrit();
        }
        return new EntreeListe(cle, false, nouvelle.or(() -> annotation), revision.succeder(modification));
    }

    public LocataireId locataire() {
        return cle.locataire();
    }

    public UsagerRef usager() {
        return cle.usager();
    }

    /** Liste × usager, dans le tenant. */
    public record Cle(LocataireId locataire, ListeTravailId liste, UsagerRef usager) {

        public Cle {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(liste, "liste");
            Objects.requireNonNull(usager, "usager");
        }
    }
}
