package ca.vinaitsolution.vinamedic.intervention.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/**
 * Une note évolutive a été générée, modifiée ou signée (EF-15, EF-34) : consigné dans la transaction de l'écriture. Types neutres
 * seulement ; jamais le contenu de la note.
 */
public record NoteJournalisee(LocataireId locataire, Acteur acteur, UUID note, UUID patient, String nature) implements EvenementDomaine {

    public static final String GENEREE = "GENEREE";
    public static final String MODIFIEE = "MODIFIEE";
    public static final String SIGNEE = "SIGNEE";

    public NoteJournalisee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(nature, "nature");
    }
}
