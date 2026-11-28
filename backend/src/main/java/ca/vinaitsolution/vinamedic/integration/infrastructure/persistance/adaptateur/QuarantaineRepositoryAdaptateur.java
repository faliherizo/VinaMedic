package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.infrastructure.chiffrement.adaptateur.ChiffrementQuarantaineAdaptateur;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot.QuarantaineDepot;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.QuarantaineJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Quarantaine chiffrée (Spring Data JPA, ADR 0009) dans la portée du tenant : le contenu n'est jamais écrit en clair. */
@Repository
public class QuarantaineRepositoryAdaptateur implements QuarantaineRepository {

    @PersistenceContext
    private EntityManager entites;
    private final QuarantaineDepot depot;
    private final ChiffrementQuarantaineAdaptateur chiffrement;
    private final PorteeLocataire portee;
    private final Horloge horloge;

    public QuarantaineRepositoryAdaptateur(QuarantaineDepot depot, ChiffrementQuarantaineAdaptateur chiffrement,
                                           PorteeLocataire portee, Horloge horloge) {
        this.depot = depot;
        this.chiffrement = chiffrement;
        this.portee = portee;
        this.horloge = horloge;
    }

    @Override
    @Transactional
    public void conserver(LocataireId locataire, MessageId message, String contenu) {
        portee.appliquer(locataire);
        entites.merge(new QuarantaineJpa(new QuarantaineJpa.Cle(locataire.valeur(), message.valeur()),
                chiffrement.chiffrer(locataire, message, contenu), horloge.maintenant()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> contenu(LocataireId locataire, MessageId message) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndMessageId(locataire.valeur(), message.valeur())
                .map(ligne -> chiffrement.dechiffrer(locataire, message, ligne.contenuChiffre()));
    }

    @Override
    @Transactional
    public void retirer(LocataireId locataire, MessageId message) {
        portee.appliquer(locataire);
        depot.retirer(locataire.valeur(), message.valeur());
    }
}
