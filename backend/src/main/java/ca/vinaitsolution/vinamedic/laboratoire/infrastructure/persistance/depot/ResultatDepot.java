package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa.ResultatJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import java.util.Optional;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes dérivées toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface ResultatDepot extends JpaRepository<ResultatJpa, UUID> {

    Optional<ResultatJpa> findByLocataireIdAndSystemeSourceAndIdentifiantSource(UUID locataireId, String systemeSource,
                                                                                String identifiantSource);

    Page<ResultatJpa> findByLocataireIdAndPatientIdOrderByRecuLeDescIdAsc(UUID locataireId, UUID patientId,
                                                                          Pageable pagination);

    List<ResultatJpa> findByLocataireIdAndIdIn(UUID locataireId, Collection<UUID> ids);

    /** Résultats ayant au moins une version prélevée dans la période ; la version courante est filtrée par l'appelant. */
    @Query("select distinct r from ResultatJpa r join r.versions v where r.locataireId = :locataire "
            + "and v.preleveLe >= :debut and v.preleveLe < :fin")
    List<ResultatJpa> prelevesEntre(@Param("locataire") UUID locataire, @Param("debut") LocalDateTime debut,
                                    @Param("fin") LocalDateTime fin, Pageable pagination);
}
