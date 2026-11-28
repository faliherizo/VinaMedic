package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;

/**
 * RAS^O17 dont l'en-tête est lisible mais dont un segment ou un champ obligatoire manque ou est mal formé (VM-04) : le besoin
 * (09_integrations_hl7.md §2) veut qu'il soit mis en quarantaine, motif nommé et rejouable, plutôt que rejeté comme illisible.
 */
public record MessagePharmacieIncomplet(String evenement, String controle) implements MessageHl7 {

    public MessagePharmacieIncomplet {
        Objects.requireNonNull(evenement, "evenement");
        Objects.requireNonNull(controle, "controle");
    }
}
