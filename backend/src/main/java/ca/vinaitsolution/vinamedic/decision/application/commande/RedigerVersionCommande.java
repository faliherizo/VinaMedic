package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;

import java.time.LocalDate;
import java.util.Map;

/** Nouveau brouillon de la règle {@code id}, préparé sur la version lue, par {@code auteur} (EF-23). */
public record RedigerVersionCommande(LocataireId locataire, RegleId id, Contenu contenu, VersionAgregat versionLue, Acteur auteur) {

    /**
     * Contenu saisi d'une version, tel que reçu (validé par {@code ContenuRegleValidator}) : stratégie, paramètres, priorité,
     * date d'effet, suggestion, délai de réarmement, activité ({@code null} : active).
     */
    public record Contenu(String strategie, Map<String, String> parametres, String priorite, LocalDate effetDu,
                          Map<String, String> suggestion, Integer delaiRearmementJours, Boolean estActive) {
    }
}
