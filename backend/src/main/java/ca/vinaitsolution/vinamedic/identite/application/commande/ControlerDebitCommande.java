package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;

import java.util.Objects;

/** Une demande anonyme de la connexion locale : origine réseau de la requête et organisation visée. */
public record ControlerDebitCommande(String origine, CodeOrganisation organisation) {

    public ControlerDebitCommande {
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(organisation, "organisation");
    }
}
