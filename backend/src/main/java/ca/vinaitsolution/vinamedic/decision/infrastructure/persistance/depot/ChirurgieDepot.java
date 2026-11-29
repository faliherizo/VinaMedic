package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.ChirurgieJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Spring Data (ADR 0009), interface minimale : lecture filtrée par tenant (aucune suppression exposée) ; RLS en second rideau. */
public interface ChirurgieDepot extends Repository<ChirurgieJpa, UUID> {

    Optional<ChirurgieJpa> findByLocataireIdAndId(UUID locataireId, UUID id);
}
