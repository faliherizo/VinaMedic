package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Stratégie de signature saisie (VM-13d) : PLATEFORME ou ETABLISSEMENT. */
public record DefinirSignatureNotesCommande(LocataireId locataire, String strategie) {

    public DefinirSignatureNotesCommande {
        Objects.requireNonNull(locataire, "locataire");
    }
}
