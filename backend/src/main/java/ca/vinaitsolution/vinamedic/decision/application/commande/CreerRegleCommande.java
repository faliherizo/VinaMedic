package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Map;

/** Nouvelle règle de dépistage et son premier brouillon, rédigés par {@code auteur} (EF-10, EF-23). */
public record CreerRegleCommande(LocataireId locataire, String code, Map<String, String> libelles,
                                 RedigerVersionCommande.Contenu contenu, Acteur auteur) {
}
