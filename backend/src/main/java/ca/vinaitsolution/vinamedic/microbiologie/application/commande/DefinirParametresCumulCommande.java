package ca.vinaitsolution.vinamedic.microbiologie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Nouvelle définition des paramètres de l'antibiogramme cumulé, préparée sur la version lue (ADR 0040). */
public record DefinirParametresCumulCommande(LocataireId locataire, Optional<Integer> seuilMinimal, List<UUID> specimensDepistage,
                                             VersionAgregat versionLue, Acteur auteur) {

    public DefinirParametresCumulCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(seuilMinimal, "seuilMinimal");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
        specimensDepistage = List.copyOf(specimensDepistage);
    }
}
