package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.InterventionJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Spring Data (ADR 0009), interface minimale : lecture filtrée par tenant, aucune suppression exposée ; RLS en second rideau. */
public interface InterventionDepot extends Repository<InterventionJpa, InterventionJpa.Cle> {

    Optional<InterventionJpa> findByLocataireIdAndId(UUID locataireId, UUID id);
}
