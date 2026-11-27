package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourDejaExistant;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.depot.SejourDepot;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa.SejourJpa;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur.ParcoursCliniqueMappeur;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur.ParcoursPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. */
@Repository
public class SejourRepositoryAdaptateur implements SejourRepository {

    private final SejourDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public SejourRepositoryAdaptateur(SejourDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Sejour sejour) {
        portee.appliquer(sejour.locataire());
        try {
            entites.persist(new SejourJpa(sejour, ParcoursCliniqueMappeur.versJpa(sejour.clinique())));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, SejourDejaExistant::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Sejour sejour) {
        portee.appliquer(sejour.locataire());
        entites.merge(new SejourJpa(sejour, ParcoursCliniqueMappeur.versJpa(sejour.clinique())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Sejour> parNumero(LocataireId locataire, InstallationRef installation, NumeroVisite numero) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndInstallationIdAndNumeroVisite(locataire.valeur(), installation.valeur(),
                numero.valeur()).map(ParcoursPersistanceMappeur::sejour);
    }
}
