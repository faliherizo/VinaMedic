package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ReceptionOccupee;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot.MessageEntrantDepot;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.MessageEntrantJpa;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.mappeur.IntegrationPersistanceMappeur;
import ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes.ProprietesReception;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;

@Repository
public class MessageRepositoryAdaptateur implements MessageRepository {

    static final String RESERVATION = "INSERT INTO integration.message (locataire_id, id, connecteur_id, controle, evenement, statut, "
            + "recu_le) VALUES (:locataire, :id, :connecteur, :controle, :evenement, 'RECU', :recu) "
            + "ON CONFLICT (locataire_id, connecteur_id, controle) DO NOTHING";
    static final String VERROU = "SELECT locataire_id, id, connecteur_id, controle, evenement, statut, motif, recu_le "
            + "FROM integration.message WHERE locataire_id = :locataire AND connecteur_id = :connecteur AND controle = :controle "
            + "FOR UPDATE";
    /**
     * Attente bornée des verrous, locale à la transaction ; rend la valeur en vigueur avant, rétablie dès la trace verrouillée pour
     * que les écritures suivantes de l'unité de travail (tête du journal d'un rejeu, pharmacie) gardent leur propre attente.
     */
    static final String ATTENTE_VERROU = "SELECT current_setting('lock_timeout') AS precedente, "
            + "set_config('lock_timeout', :attente, true) AS appliquee";
    static final String ATTENTE_RETABLIE = "SELECT set_config('lock_timeout', :attente, true)";
    /** SQLSTATE PostgreSQL d'une attente de verrou dépassée. */
    static final String VERROU_NON_OBTENU = "55P03";

    private final MessageEntrantDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final Duration attenteVerrou;

    public MessageRepositoryAdaptateur(MessageEntrantDepot depot, EntityManager entites, PorteeLocataire portee,
                                       ProprietesReception reception) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.attenteVerrou = reception.attenteVerrouMaximale();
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
     * exception). Exige l'unité de travail de l'appelant (MANDATORY) : hors d'elle, une trace {@code RECU} serait validée seule.
     * L'attente d'une réception concurrente est bornée ({@code lock_timeout}) ; dépassée, {@link ReceptionOccupee}. La borne ne vaut
     * que pour la réservation : la valeur précédente est rétablie aussitôt la trace verrouillée.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<MessageEntrant> reserver(MessageEntrant recu) {
        portee.appliquer(recu.locataire());
        Object[] attentes = (Object[]) entites.createNativeQuery(ATTENTE_VERROU)
                .setParameter("attente", attenteVerrou.toMillis() + "ms").getSingleResult();
        Optional<MessageEntrant> existante;
        try {
            existante = reserverSousVerrou(recu);
        } catch (RuntimeException erreur) {
            throw estVerrouNonObtenu(erreur) ? new ReceptionOccupee(attenteVerrou) : erreur;
        }
        entites.createNativeQuery(ATTENTE_RETABLIE).setParameter("attente", attentes[0].toString()).getSingleResult();
        return existante;
    }

    private Optional<MessageEntrant> reserverSousVerrou(MessageEntrant recu) {
        int reservees = entites.createNativeQuery(RESERVATION).setParameter("locataire", recu.locataire().valeur())
                .setParameter("id", recu.id().valeur()).setParameter("connecteur", recu.connecteur().valeur())
                .setParameter("controle", recu.reception().controle()).setParameter("evenement", recu.reception().evenement())
                .setParameter("recu", recu.reception().recuLe()).executeUpdate();
        MessageEntrantJpa ligne = (MessageEntrantJpa) entites.createNativeQuery(VERROU, MessageEntrantJpa.class)
                .setParameter("locataire", recu.locataire().valeur()).setParameter("connecteur", recu.connecteur().valeur())
                .setParameter("controle", recu.reception().controle()).getSingleResult();
        return reservees == 1 ? Optional.empty() : Optional.of(IntegrationPersistanceMappeur.message(ligne));
    }

    static boolean estVerrouNonObtenu(Throwable erreur) {
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && VERROU_NON_OBTENU.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MessageEntrant> parId(LocataireId locataire, MessageId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(IntegrationPersistanceMappeur::message);
    }
}
