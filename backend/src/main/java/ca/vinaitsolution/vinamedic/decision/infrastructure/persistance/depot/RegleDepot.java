package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.RegleJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data (ADR 0009), interface minimale : lectures filtrées par tenant (aucune suppression exposée) ; RLS en second rideau. */
public interface RegleDepot extends Repository<RegleJpa, UUID> {

    Optional<RegleJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<RegleJpa> findByLocataireIdOrderByCodeAsc(UUID locataireId, Limit limite);

    long countByLocataireId(UUID locataireId);
}
