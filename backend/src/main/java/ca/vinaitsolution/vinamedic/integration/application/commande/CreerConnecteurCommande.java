package ca.vinaitsolution.vinamedic.integration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Nouveau connecteur : code, nom, système source, installation émettrice, types d'identifiant du dossier et provincial. */
public record CreerConnecteurCommande(LocataireId locataire, String code, String nom, Configuration configuration) {

    public record Configuration(String systemeSource, Optional<UUID> installation, String typeDossier,
                                Optional<String> typeProvincial) {
    }
}
