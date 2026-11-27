package ca.vinaitsolution.vinamedic.retention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.retention.application.port.PurgeLecture;
import ca.vinaitsolution.vinamedic.retention.application.vue.PurgeVue;
import ca.vinaitsolution.vinamedic.retention.domaine.entite.Purge;
import ca.vinaitsolution.vinamedic.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinamedic.retention.domaine.port.RegistrePurgesRepository;
import ca.vinaitsolution.vinamedic.retention.infrastructure.persistance.depot.PurgeDepot;
import ca.vinaitsolution.vinamedic.retention.infrastructure.persistance.jpa.PurgeJpa;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Registre des purges sur Spring Data JPA (ADR 0009) : ajout seul, lecture paginée ; tenant appliqué (RLS). */
@Repository
public class RegistrePurgesRepositoryAdaptateur implements RegistrePurgesRepository, PurgeLecture {

    private final PurgeDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public RegistrePurgesRepositoryAdaptateur(PurgeDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void consigner(Purge purge) {
        portee.appliquer(purge.locataire());
        entites.persist(new PurgeJpa(new PurgeJpa.Cle(purge.locataire().valeur(), purge.id().valeur()),
                new PurgeJpa.Bilan(purge.categorie().name(), purge.avant(), purge.detruites()), purge.executeeLe(),
                new PurgeJpa.Origine(purge.origine().operation().name(), purge.origine().acteur())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PurgeVue> lister(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<PurgeJpa> page = depot.recentes(locataire.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(page.getContent().stream().map(RegistrePurgesRepositoryAdaptateur::vue).toList(), pagination.page(),
                pagination.taille(), page.getTotalElements());
    }

    /** Famille déduite de la catégorie du code ; catégorie retirée du code : famille inconnue. */
    private static PurgeVue vue(PurgeJpa jpa) {
        String famille = CategorieRetention.parNom(jpa.categorie()).map(categorie -> categorie.famille().name()).orElse("INCONNUE");
        return new PurgeVue(jpa.id(), new PurgeVue.Cible(jpa.categorie(), famille, jpa.operation()), jpa.avant(), jpa.detruites(),
                jpa.executeeLe(), jpa.acteur());
    }
}
