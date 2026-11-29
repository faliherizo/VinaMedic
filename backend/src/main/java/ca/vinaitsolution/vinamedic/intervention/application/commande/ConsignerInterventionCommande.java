package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;
import java.util.UUID;

/**
 * Consigner une intervention (EF-13) pour un usager, en réponse à une alerte le cas échéant : la version lue de l'alerte
 * accompagne alors la demande (séquence S2, ADR 0040). Saisie brute, validée par le gestionnaire.
 */
public record ConsignerInterventionCommande(LocataireId locataire, Demande demande, Optional<VersionAgregat> versionAlerte,
                                            Acteur auteur) {

    /** Saisie : usager (obligatoire), alerte, type, recommandation, résultat. */
    public record Demande(UUID patientId, Optional<UUID> alerteId, String type, String recommandation, Optional<String> resultat) {
    }
}
