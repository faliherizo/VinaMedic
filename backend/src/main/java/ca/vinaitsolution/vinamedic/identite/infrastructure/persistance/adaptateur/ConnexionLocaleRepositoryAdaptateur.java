package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinamedic.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.CompteLocalDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.ParametresConnexionLocaleDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.ParametresConnexionLocaleJpa;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.mappeur.ConnexionLocaleMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Paramètres de la connexion locale et comptes locaux sur Spring Data JPA (ADR 0009, ADR 0039), dans la portée du tenant. */
@Repository
public class ConnexionLocaleRepositoryAdaptateur implements ParametresConnexionLocaleRepository, CompteLocalRepository {

    private final Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Dépôts Spring Data des deux tables. */
    public record Depots(ParametresConnexionLocaleDepot parametres, CompteLocalDepot comptes) {
    }

    public ConnexionLocaleRepositoryAdaptateur(ParametresConnexionLocaleDepot parametres, CompteLocalDepot comptes, EntityManager entites,
                                               PorteeLocataire portee) {
        this.depots = new Depots(parametres, comptes);
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void enregistrer(ParametresConnexionLocale parametres) {
        portee.appliquer(parametres.locataire());
        entites.merge(new ParametresConnexionLocaleJpa(parametres));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresConnexionLocale> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depots.parametres().findById(locataire.valeur()).map(ConnexionLocaleMappeur::parametres);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CompteLocal> charger(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depots.comptes().findByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur())
                .map(ConnexionLocaleMappeur::compte);
    }

    @Override
    @Transactional
    public Optional<CompteLocal> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depots.comptes().findVerrouilleByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur())
                .map(ConnexionLocaleMappeur::compte);
    }

    @Override
    @Transactional
    public void enregistrer(CompteLocal compte) {
        portee.appliquer(compte.locataire());
        entites.merge(ConnexionLocaleMappeur.enregistrement(compte));
        entites.flush();
    }
}
