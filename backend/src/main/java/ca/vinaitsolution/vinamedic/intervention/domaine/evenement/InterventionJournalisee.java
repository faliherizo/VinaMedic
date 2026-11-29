package ca.vinaitsolution.vinamedic.intervention.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/**
 * Une entrée vient d'être ajoutée à l'historique d'une intervention (VM-12, EF-34) : consignée de façon synchrone au journal de
 * preuve par {@code audit}, dans la transaction de l'écriture. Types neutres seulement ; nature {@code CONSIGNATION|SUIVI|
 * CORRECTION} ; aucun texte clinique.
 */
public record InterventionJournalisee(LocataireId locataire, Acteur acteur, UUID intervention, UUID patient, String nature)
        implements EvenementDomaine {

    public InterventionJournalisee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(intervention, "intervention");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(nature, "nature");
    }
}
