package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;

/**
 * RDE^O11 (ordonnance) ou RDS^O13 (distribution) d'un système de pharmacie (VM-04) : accepté et acquitté, sans effet — la
 * consommation se calcule sur les administrations ; la conservation des ordonnances relève de VM-10. Seul l'en-tête est lu.
 */
public record MessageOrdonnance(String type, String evenement, String controle) implements MessageHl7 {

    public MessageOrdonnance {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(evenement, "evenement");
        Objects.requireNonNull(controle, "controle");
    }
}
