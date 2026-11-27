package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AntimicrobienJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes dérivées toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface AntimicrobienDepot extends JpaRepository<AntimicrobienJpa, UUID> {

    Optional<AntimicrobienJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<AntimicrobienJpa> findByLocataireIdAndCode(UUID locataireId, String code);

    Page<AntimicrobienJpa> findByLocataireIdOrderByCodeAsc(UUID locataireId, Pageable pagination);
}
