package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.DepotNoteJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Dépôts de notes (VM-13c) : chargement sous verrou, envois en attente sautant les lignes verrouillées, lectures paginées. */
public interface DepotNoteDepot extends Repository<DepotNoteJpa, DepotNoteJpa.Cle> {

    void save(DepotNoteJpa depot);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DepotNoteJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<DepotNoteJpa> findFirstByLocataireIdAndNoteIdOrderByVersionDeposeeDesc(UUID locataireId, UUID noteId);

    List<DepotNoteJpa> findByLocataireIdAndNoteIdOrderByVersionDeposeeAsc(UUID locataireId, UUID noteId);

    @Query(nativeQuery = true, value = "SELECT * FROM intervention.depot_note WHERE locataire_id = :locataire AND statut = 'EN_ATTENTE' "
            + "AND strategie = 'HL7_MDM' ORDER BY cree_le, id LIMIT :limite FOR UPDATE SKIP LOCKED")
    List<DepotNoteJpa> aEnvoyer(@Param("locataire") UUID locataire, @Param("limite") int limite);

    @Query("SELECT d FROM DepotNoteJpa d WHERE d.locataireId = :locataire AND (:statut IS NULL OR d.statut = :statut) "
            + "AND (:strategie IS NULL OR d.strategie = :strategie) ORDER BY d.creeLe, d.id")
    Page<DepotNoteJpa> lister(@Param("locataire") UUID locataire, @Param("statut") String statut, @Param("strategie") String strategie,
                              Pageable page);
}
