package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.MessageEntrantJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MessageEntrantDepot extends JpaRepository<MessageEntrantJpa, UUID> {

    Optional<MessageEntrantJpa> findByLocataireIdAndConnecteurIdAndControle(UUID locataireId, UUID connecteurId,
                                                                            String controle);

    Optional<MessageEntrantJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Page<MessageEntrantJpa> findByLocataireIdAndStatutOrderByRecuLeDesc(UUID locataireId, String statut, Pageable page);
}
