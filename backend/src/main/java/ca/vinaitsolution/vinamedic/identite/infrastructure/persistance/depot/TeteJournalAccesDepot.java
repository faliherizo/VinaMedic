package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.TeteJournalAccesJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Tête de la chaîne du journal des accès (VM-21) : créée vide au premier besoin, verrouillée pour écrire, lue pour vérifier. */
public interface TeteJournalAccesDepot extends Repository<TeteJournalAccesJpa, UUID> {

    /** Crée la tête vide du tenant si elle n'existe pas (deux premières écritures concurrentes : une seule insertion). */
    @Modifying
    @Query(value = "INSERT INTO identite.tete_journal_acces (locataire_id, rang, empreinte) VALUES (:locataire, 0, :empreinte) "
            + "ON CONFLICT (locataire_id) DO NOTHING", nativeQuery = true)
    void initialiser(@Param("locataire") UUID locataire, @Param("empreinte") String empreinte);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TeteJournalAccesJpa t WHERE t.locataireId = :locataire")
    Optional<TeteJournalAccesJpa> verrouiller(@Param("locataire") UUID locataire);

    Optional<TeteJournalAccesJpa> findByLocataireId(UUID locataireId);
}
