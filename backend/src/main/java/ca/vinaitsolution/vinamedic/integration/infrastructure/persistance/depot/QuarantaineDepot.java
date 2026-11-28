package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.QuarantaineJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Contenus en quarantaine du tenant. */
public interface QuarantaineDepot extends Repository<QuarantaineJpa, QuarantaineJpa.Cle> {

    Optional<QuarantaineJpa> findByLocataireIdAndMessageId(UUID locataireId, UUID messageId);

    /** Parmi ces messages, ceux dont le contenu est conservé (rejouables) : une requête par page de la file des exceptions. */
    @Query("SELECT q.messageId FROM QuarantaineJpa q WHERE q.locataireId = :locataire AND q.messageId IN :messages")
    List<UUID> conserves(@Param("locataire") UUID locataire, @Param("messages") Collection<UUID> messages);

    @Modifying
    @Query("DELETE FROM QuarantaineJpa q WHERE q.locataireId = :locataire AND q.messageId = :message")
    int retirer(@Param("locataire") UUID locataire, @Param("message") UUID message);
}
