package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AntimicrobienJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes dérivées toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface AntimicrobienDepot extends JpaRepository<AntimicrobienJpa, UUID> {

    Optional<AntimicrobienJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<AntimicrobienJpa> findByLocataireIdAndCode(UUID locataireId, String code);

    /**
     * Verrou optimiste (ADR 0041) : avance la version si elle vaut encore celle lue ; la ligne reste verrouillée jusqu'à la fin de
     * la transaction, et une écriture concurrente attend puis ne trouve plus la version (0 ligne).
     */
    @Modifying
    @Query("update AntimicrobienJpa a set a.version = a.version + 1 "
            + "where a.locataireId = :locataire and a.id = :id and a.version = :version")
    int avancerVersion(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("version") long version);
}
