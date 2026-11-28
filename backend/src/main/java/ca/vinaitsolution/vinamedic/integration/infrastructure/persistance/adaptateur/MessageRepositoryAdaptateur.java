package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot.MessageEntrantDepot;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.MessageEntrantJpa;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.mappeur.IntegrationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public class MessageRepositoryAdaptateur implements MessageRepository {

    private final MessageEntrantDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public MessageRepositoryAdaptateur(MessageEntrantDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    /** {@code merge} : insère une première réception, remplace la trace d'un message en exception renvoyé (même identifiant). */
    @Override
    @Transactional
    public void enregistrer(MessageEntrant message) {
        portee.appliquer(message.locataire());
        entites.merge(new MessageEntrantJpa(message));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MessageEntrant> parControle(LocataireId locataire, ConnecteurId connecteur, String controle) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndConnecteurIdAndControle(locataire.valeur(), connecteur.valeur(), controle)
                .map(IntegrationPersistanceMappeur::message);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MessageEntrant> parId(LocataireId locataire, MessageId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(IntegrationPersistanceMappeur::message);
    }
}
