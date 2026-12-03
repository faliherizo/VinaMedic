package ca.vinaitsolution.vinamedic.intervention.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/**
 * Le PDF d'une note va être remis au dossier de l'usager (VM-13c, R-3) : envoi HL7 ou récupération par le système de l'établissement.
 * Il divulgue le NAM et le numéro de dossier ; consigné de façon synchrone avant toute lecture, comme l'impression.
 */
public record NoteDeposee(LocataireId locataire, Acteur acteur, UUID note, UUID patient) implements EvenementDomaine {

    public NoteDeposee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(patient, "patient");
    }
}
