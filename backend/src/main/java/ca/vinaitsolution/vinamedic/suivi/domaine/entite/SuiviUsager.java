package ca.vinaitsolution.vinamedic.suivi.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.SuiviTransfere;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.DestinataireIdentique;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Suivi d'un usager (EF-17, MCD : SUIVI_USAGER) : la personne qui en répond et depuis quand. Pris en charge une fois, puis
 * transféré d'une personne à une autre ; chaque changement publie {@link SuiviTransfere}, journalisé par {@code audit}.
 */
public record SuiviUsager(LocataireId locataire, UsagerRef usager, Acteur responsable, Instant depuis, Revision revision) {

    public SuiviUsager {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(usager, "usager");
        Objects.requireNonNull(responsable, "responsable");
        Objects.requireNonNull(depuis, "depuis");
        Objects.requireNonNull(revision, "revision");
    }

    /** Première prise en charge, par l'auteur pour lui-même ou pour une autre personne. */
    public static Changement prendreEnCharge(LocataireId locataire, UsagerRef usager, Acteur responsable, ActionDatee auteur) {
        SuiviUsager suivi = new SuiviUsager(locataire, usager, responsable, auteur.le(),
                Revision.initiale(auteur.auteur(), auteur.le()));
        return new Changement(suivi, new SuiviTransfere(locataire, auteur.auteur(), usager.valeur(), Optional.empty(), responsable,
                auteur.le()));
    }

    /**
     * Transfert à une autre personne, sur la version lue.
     *
     * @throws DestinataireIdentique si elle suit déjà l'usager
     */
    public Changement transferer(Acteur destinataire, Modification modification) {
        if (destinataire.equals(responsable)) {
            throw new DestinataireIdentique();
        }
        SuiviUsager suivi = new SuiviUsager(locataire, usager, destinataire, modification.le(), revision.succeder(modification));
        return new Changement(suivi, new SuiviTransfere(locataire, modification.auteur(), usager.valeur(), Optional.of(responsable),
                destinataire, modification.le()));
    }

    /** Nouvel état du suivi et l'événement à journaliser. */
    public record Changement(SuiviUsager suivi, SuiviTransfere evenement) {

        public Changement {
            Objects.requireNonNull(suivi, "suivi");
            Objects.requireNonNull(evenement, "evenement");
        }
    }
}
