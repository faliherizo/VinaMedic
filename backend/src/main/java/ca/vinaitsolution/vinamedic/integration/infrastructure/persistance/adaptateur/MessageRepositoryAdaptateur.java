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

    static final String RESERVATION = "INSERT INTO integration.message (locataire_id, id, connecteur_id, controle, evenement, statut, "
            + "recu_le) VALUES (:locataire, :id, :connecteur, :controle, :evenement, 'RECU', :recu) "
            + "ON CONFLICT (locataire_id, connecteur_id, controle) DO NOTHING";
    static final String VERROU = "SELECT * FROM integration.message WHERE locataire_id = :locataire AND connecteur_id = :connecteur "
            + "AND controle = :controle FOR UPDATE";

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

    /**
     * {@code INSERT … ON CONFLICT DO NOTHING} : une réception concurrente du même MSH-10 attend ici la fin de la première ; puis
     * {@code SELECT … FOR UPDATE} garde la trace verrouillée jusqu'à la fin de l'unité de travail (rejeux, renvois d'un message en
     * exception).
     */
    @Override
    @Transactional
    public Optional<MessageEntrant> reserver(MessageEntrant recu) {
        portee.appliquer(recu.locataire());
        int reservees = entites.createNativeQuery(RESERVATION).setParameter("locataire", recu.locataire().valeur())
                .setParameter("id", recu.id().valeur()).setParameter("connecteur", recu.connecteur().valeur())
                .setParameter("controle", recu.reception().controle()).setParameter("evenement", recu.reception().evenement())
                .setParameter("recu", recu.reception().recuLe()).executeUpdate();
        MessageEntrantJpa ligne = (MessageEntrantJpa) entites.createNativeQuery(VERROU, MessageEntrantJpa.class)
                .setParameter("locataire", recu.locataire().valeur()).setParameter("connecteur", recu.connecteur().valeur())
                .setParameter("controle", recu.reception().controle()).getSingleResult();
        return reservees == 1 ? Optional.empty() : Optional.of(IntegrationPersistanceMappeur.message(ligne));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MessageEntrant> parId(LocataireId locataire, MessageId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(IntegrationPersistanceMappeur::message);
    }
}
