package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.LotMigrationJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/** Rapports des lots de migration ; la RLS reste le second rideau. */
public interface LotMigrationDepot extends JpaRepository<LotMigrationJpa, UUID> {

    Page<LotMigrationJpa> findByLocataireIdOrderByChargeLeDescIdAsc(UUID locataireId, Pageable page);
}
