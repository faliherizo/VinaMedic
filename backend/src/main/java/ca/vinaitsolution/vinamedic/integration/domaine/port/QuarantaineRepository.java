package ca.vinaitsolution.vinamedic.integration.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;

import java.util.Optional;

/**
 * Contenu d'un message en quarantaine, conservé pour son rejeu après correction (EF-21, ADR 0042) : chiffré au repos par
 * l'adaptateur, jamais journalisé, effacé dès que le message est traité. La trace du message reste sans contenu (ENF-21 ;
 * chiffrement au repos : ENF-08).
 */
public interface QuarantaineRepository {

    /** Conserve (ou remplace) le contenu du message en exception. */
    void conserver(LocataireId locataire, MessageId message, String contenu);

    /** Le contenu conservé, en clair ; vide s'il ne l'a pas été. */
    Optional<String> contenu(LocataireId locataire, MessageId message);

    /** Efface le contenu conservé, s'il existe. */
    void retirer(LocataireId locataire, MessageId message);
}
