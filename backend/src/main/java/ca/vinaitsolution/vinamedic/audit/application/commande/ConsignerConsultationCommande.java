package ca.vinaitsolution.vinamedic.audit.application.commande;

import ca.vinaitsolution.vinamedic.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

public record ConsignerConsultationCommande(LocataireId locataire, Acteur acteur, Objet objet,
                                            Optional<String> motif) {

    /** Nature et éléments consultés. */
    public record Objet(NatureConsultation nature, UUID patient, UUID element) {
    }
}
