package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;

import java.util.Optional;

/** Corriger l'intervention par une entrée motivée (ADR 0052), sur la version lue (ADR 0040). Saisie brute, validée ensuite. */
public record CorrigerInterventionCommande(LocataireId locataire, InterventionId id, Demande demande, VersionAgregat versionLue,
                                           Acteur auteur) {

    /** Saisie : motif (obligatoire), valeurs corrigées. */
    public record Demande(String motif, Optional<String> type, Optional<String> resultat, Optional<String> recommandation) {
    }
}
