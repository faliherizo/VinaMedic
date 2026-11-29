package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.ListeTravailJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/** Listes de travail en lecture ; l'insertion passe par l'{@code EntityManager}, la modification par une requête conditionnelle. */
public interface ListeTravailDepot extends Repository<ListeTravailJpa, ListeTravailJpa.Cle> {

    Optional<ListeTravailJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    long countByLocataireId(UUID locataireId);

    Page<ListeTravailJpa> findByLocataireIdOrderByNomAscIdAsc(UUID locataireId, Pageable page);

    /** Listes de spécialité et personnelles, plus les listes de ces unités seulement. */
    @Query("SELECT l FROM ListeTravailJpa l WHERE l.locataireId = :locataire AND (l.naturePortee <> 'UNITE' OR l.uniteId IN :unites) "
            + "ORDER BY l.nom, l.id")
    Page<ListeTravailJpa> visibles(@Param("locataire") UUID locataire, @Param("unites") Collection<UUID> unites, Pageable page);
}
