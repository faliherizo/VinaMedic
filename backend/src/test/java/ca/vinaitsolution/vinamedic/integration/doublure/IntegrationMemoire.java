package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.CodeConnecteurDejaUtilise;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ReceptionOccupee;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Doublure des dépôts de l'intégration : même contrat que les adaptateurs JPA (unicité du code, idempotence du contrôle,
 * quarantaine par tenant et message).
 */
public class IntegrationMemoire implements ConnecteurRepository, MessageRepository, QuarantaineRepository, UniteDeTravail {

    private final List<Connecteur> connecteurs = new ArrayList<>();
    private final List<MessageEntrant> messages = new ArrayList<>();
    private Optional<Duration> occupee = Optional.empty();
    private final Map<String, String> quarantaine = new HashMap<>();

    @Override
    public void ajouter(Connecteur connecteur) {
        if (parCode(connecteur.locataire(), connecteur.definition().code()).isPresent()) {
            throw new CodeConnecteurDejaUtilise();
        }
        connecteurs.add(copie(connecteur));
    }

    @Override
    public void mettreAJour(Connecteur connecteur) {
        connecteurs.removeIf(existant -> existant.id().equals(connecteur.id()));
        connecteurs.add(copie(connecteur));
    }

    @Override
    public Optional<Connecteur> charger(LocataireId locataire, ConnecteurId id) {
        return connecteurs.stream().filter(connecteur -> connecteur.locataire().equals(locataire)
                && connecteur.id().equals(id)).findFirst().map(IntegrationMemoire::copie);
    }

    @Override
    public Optional<Connecteur> parCode(LocataireId locataire, CodeConnecteur code) {
        return connecteurs.stream().filter(connecteur -> connecteur.locataire().equals(locataire)
                && connecteur.definition().code().equals(code)).findFirst().map(IntegrationMemoire::copie);
    }

    @Override
    public void enregistrer(MessageEntrant message) {
        messages.removeIf(existant -> existant.id().equals(message.id()));
        messages.add(message);
    }

    @Override
    public Optional<MessageEntrant> parControle(LocataireId locataire, ConnecteurId connecteur, String controle) {
        return messages.stream().filter(message -> message.locataire().equals(locataire)
                && message.connecteur().equals(connecteur) && message.reception().controle().equals(controle)).findFirst();
    }

    /**
     * Unité de travail sur les traces et la quarantaine, comme PostgreSQL : un refus annule ce qu'elle a écrit, dont la trace
     * {@code RECU} réservée en tête (VM-04b).
     */
    @Override
    public <T> T executer(Supplier<T> traitement) {
        List<MessageEntrant> traces = new ArrayList<>(messages);
        Map<String, String> contenus = new HashMap<>(quarantaine);
        try {
            return traitement.get();
        } catch (RuntimeException refus) {
            messages.clear();
            messages.addAll(traces);
            quarantaine.clear();
            quarantaine.putAll(contenus);
            throw refus;
        }
    }

    /**
     * Fait attendre trop longtemps chaque réservation, comme une trace tenue par une réception concurrente au-delà du
     * {@code lock_timeout} de PostgreSQL : la réservation est refusée pour {@code attente}.
     */
    public void occuperLesReservations(Duration attente) {
        occupee = Optional.of(attente);
    }

    @Override
    public Optional<MessageEntrant> reserver(MessageEntrant recu) {
        if (occupee.isPresent()) {
            throw new ReceptionOccupee(occupee.get());
        }
        Optional<MessageEntrant> existante = parControle(recu.locataire(), recu.connecteur(), recu.reception().controle());
        if (existante.isEmpty()) {
            messages.add(recu);
        }
        return existante;
    }

    @Override
    public Optional<MessageEntrant> parId(LocataireId locataire, MessageId id) {
        return messages.stream().filter(message -> message.locataire().equals(locataire) && message.id().equals(id)).findFirst();
    }

    @Override
    public void conserver(LocataireId locataire, MessageId message, String contenu) {
        quarantaine.put(cle(locataire, message), contenu);
    }

    @Override
    public Optional<String> contenu(LocataireId locataire, MessageId message) {
        return Optional.ofNullable(quarantaine.get(cle(locataire, message)));
    }

    @Override
    public void retirer(LocataireId locataire, MessageId message) {
        quarantaine.remove(cle(locataire, message));
    }

    private static String cle(LocataireId locataire, MessageId message) {
        return locataire.valeur() + "/" + message.valeur();
    }

    public List<MessageEntrant> messages() {
        return List.copyOf(messages);
    }

    private static Connecteur copie(Connecteur connecteur) {
        return new Connecteur(connecteur.id(), connecteur.locataire(), new Connecteur.Etat(connecteur.definition(),
                connecteur.parametres(), connecteur.estActif()));
    }
}
