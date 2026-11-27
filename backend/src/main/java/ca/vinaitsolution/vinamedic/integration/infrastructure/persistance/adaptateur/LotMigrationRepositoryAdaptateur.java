package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.integration.application.mappeur.LotMigrationMappeur;
import ca.vinaitsolution.vinamedic.integration.application.port.LotMigrationLecture;
import ca.vinaitsolution.vinamedic.integration.application.vue.LotMigrationVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.LotMigration;
import ca.vinaitsolution.vinamedic.integration.domaine.port.LotMigrationRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.BilanLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.LotMigrationId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.RejetsCause;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot.LotMigrationDepot;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.LotMigrationJpa;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/** Rapports des lots de migration sur Spring Data JPA (ADR 0009), dans la portée du tenant. */
@Repository
public class LotMigrationRepositoryAdaptateur implements LotMigrationRepository, LotMigrationLecture {

    private static final TypeReference<Map<String, RejetsCause>> CAUSES = new TypeReference<>() {
    };

    private final LotMigrationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final JsonMapper json;

    public LotMigrationRepositoryAdaptateur(LotMigrationDepot depot, EntityManager entites, PorteeLocataire portee, JsonMapper json) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.json = json;
    }

    @Override
    @Transactional
    public void ajouter(LotMigration lot) {
        portee.appliquer(lot.locataire());
        BilanLot bilan = lot.bilan();
        entites.persist(new LotMigrationJpa(lot.id().valeur(), lot.locataire().valeur(), new LotMigrationJpa.Chargement(
                lot.chargement().connecteur().valeur(), lot.chargement().le()), new LotMigrationJpa.Bilan(bilan.traites(), bilan.sansEffet(),
                bilan.doublons(), bilan.rejetes(), json.writeValueAsString(bilan.causes()))));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LotMigrationVue> lots(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<LotMigrationJpa> page = depot.findByLocataireIdOrderByChargeLeDescIdAsc(locataire.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(page.getContent().stream().map(this::vue).toList(), pagination.page(), pagination.taille(), page.getTotalElements());
    }

    private LotMigrationVue vue(LotMigrationJpa jpa) {
        LotMigrationJpa.Bilan bilan = jpa.bilan();
        return LotMigrationMappeur.vue(new LotMigration(new LotMigrationId(jpa.id()), new LocataireId(jpa.locataireId()),
                new LotMigration.Chargement(new CodeConnecteur(jpa.chargement().connecteur()), jpa.chargement().le()),
                new BilanLot(bilan.traites(), bilan.sansEffet(), bilan.doublons(), bilan.rejetes(), json.readValue(bilan.causes(), CAUSES))));
    }
}
