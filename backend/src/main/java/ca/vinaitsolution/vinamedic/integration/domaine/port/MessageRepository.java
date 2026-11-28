package ca.vinaitsolution.vinamedic.integration.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;

import java.util.Optional;

public interface MessageRepository {

    /** Enregistre la trace, ou remplace celle du même identifiant de contrôle (retraitement d'un message en exception). */
    void enregistrer(MessageEntrant message);

    Optional<MessageEntrant> parControle(LocataireId locataire, ConnecteurId connecteur, String controle);

    /**
     * Réserve la trace de ce message (statut {@code RECU}) en tête de l'unité de travail, ou verrouille celle qui porte déjà son
     * identifiant de contrôle jusqu'à la fin de l'unité : deux réceptions du même MSH-10 se succèdent, jamais ne se chevauchent
     * (VM-04, ADR 0042). Rend la trace déjà présente ; vide si celle-ci vient d'être réservée.
     */
    Optional<MessageEntrant> reserver(MessageEntrant recu);

    /** La trace de cet identifiant dans le tenant (rejeu depuis l'écran des exceptions, VM-04). */
    Optional<MessageEntrant> parId(LocataireId locataire, MessageId id);
}
