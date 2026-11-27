package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.ConnecteurJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes dérivées toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface ConnecteurDepot extends JpaRepository<ConnecteurJpa, UUID> {

    Optional<ConnecteurJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<ConnecteurJpa> findByLocataireIdAndCode(UUID locataireId, String code);

    List<ConnecteurJpa> findFirst200ByLocataireIdOrderByCode(UUID locataireId);
}
