package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;

/**
 * Annuaire de l'organisme saisi par l'administrateur (ADR 0045), sur la version lue ({@code If-Match}, ADR 0040). Jamais de secret :
 * celui du compte de service est au coffre. Journalisée (MT-05).
 */
public record ConfigurerAnnuaireCommande(LocataireId locataire, boolean estActif, Champs champs, VersionAgregat versionLue,
                                         Acteur auteur) {

    /** Valeurs saisies, telles que reçues ; validées par leurs objets valeur. */
    public record Champs(String url, String baseRecherche, String attributIdentifiant, String baseGroupes, String compteService,
                         String certificatAutorite) {
    }
}
