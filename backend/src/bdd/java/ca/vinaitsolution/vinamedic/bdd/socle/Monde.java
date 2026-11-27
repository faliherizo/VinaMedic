package ca.vinaitsolution.vinamedic.bdd.socle;

import io.cucumber.spring.ScenarioScope;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * État d'un scénario (une instance par scénario) : un tenant neuf (les scénarios ne partagent aucune donnée), les identifiants créés
 * nommés par le scénario, le profil courant et la dernière réponse de l'API.
 */
@ScenarioScope
public class Monde {

    private final UUID locataire = UUID.randomUUID();
    private final Map<String, String> identifiants = new HashMap<>();
    private Reponse derniere;

    public UUID locataire() {
        return locataire;
    }

    public void retenir(String nom, String valeur) {
        identifiants.put(nom, valeur);
    }

    public String identifiant(String nom) {
        return Optional.ofNullable(identifiants.get(nom))
                .orElseThrow(() -> new IllegalStateException("Aucun identifiant « " + nom + " » retenu par ce scénario"));
    }

    /** Remplace chaque {@code ${nom}} par l'identifiant retenu (ou le tenant pour {@code ${locataire}}). */
    public String remplir(String gabarit) {
        String rempli = gabarit.replace("${locataire}", locataire.toString());
        for (Map.Entry<String, String> entree : identifiants.entrySet()) {
            rempli = rempli.replace("${" + entree.getKey() + "}", entree.getValue());
        }
        if (rempli.contains("${")) {
            throw new IllegalStateException("Gabarit incomplet : " + rempli.substring(rempli.indexOf("${")));
        }
        return rempli;
    }

    public void repondu(Reponse reponse) {
        derniere = reponse;
    }

    public Reponse derniere() {
        return Optional.ofNullable(derniere).orElseThrow(() -> new IllegalStateException("Aucune requête envoyée par ce scénario"));
    }

    /** Réponse de l'API : statut, corps (texte), type de contenu et nom du fichier joint (export). */
    public record Reponse(int statut, String corps, String typeContenu, String disposition) {
    }
}
