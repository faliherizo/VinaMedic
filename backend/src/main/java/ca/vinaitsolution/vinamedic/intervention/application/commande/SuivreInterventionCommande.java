package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;

import java.time.LocalDate;
import java.util.Optional;

/** Ajouter un suivi daté à l'intervention (EF-13), sur la version lue (ADR 0040). Saisie brute, validée par le gestionnaire. */
public record SuivreInterventionCommande(LocataireId locataire, InterventionId id, Demande demande, VersionAgregat versionLue,
                                         Acteur auteur) {

    /** Saisie : jour du suivi, commentaire, résultat obtenu. */
    public record Demande(LocalDate date, String commentaire, Optional<String> resultat) {
    }
}
