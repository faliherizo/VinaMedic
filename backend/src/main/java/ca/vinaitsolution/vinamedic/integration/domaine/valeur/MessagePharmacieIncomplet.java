package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;

/**
 * RAS^O17 dont l'en-tête est lisible mais dont le corps ne peut pas être appliqué (VM-04) : un segment ou un champ obligatoire
 * manque ou est mal formé, ou l'identifiant de l'administration chez la source est invalide (VM-04b). Le besoin
 * (09_integrations_hl7.md §2) veut un motif nommé plutôt qu'un rejet comme illisible ; seule la source peut le corriger.
 */
public record MessagePharmacieIncomplet(String evenement, String controle, Defaut defaut) implements MessageHl7 {

    /** Ce qui empêche d'appliquer le message. */
    public enum Defaut {
        SEGMENT_OBLIGATOIRE_ABSENT,
        IDENTIFIANT_SOURCE_INVALIDE
    }

    public MessagePharmacieIncomplet {
        Objects.requireNonNull(evenement, "evenement");
        Objects.requireNonNull(controle, "controle");
        Objects.requireNonNull(defaut, "defaut");
    }
}
