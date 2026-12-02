package ca.vinaitsolution.vinamedic.intervention.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/**
 * Le PDF d'une note va être produit (EF-16) : il divulgue le NAM et le numéro de dossier. Publié avant toute lecture des
 * identifiants ; le module audit le consigne de façon synchrone, et s'il échoue rien n'est rendu (Loi 25, ADR 0006).
 */
public record NoteImprimee(LocataireId locataire, Acteur acteur, UUID note, UUID patient) implements EvenementDomaine {

    public NoteImprimee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(patient, "patient");
    }
}
