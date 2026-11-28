package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.DefiSecondFacteurJpa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Défis du second facteur en cours (ADR 0045). */
public interface DefiSecondFacteurDepot extends Repository<DefiSecondFacteurJpa, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DefiSecondFacteurJpa> findVerrouilleByLocataireIdAndEmpreinte(UUID locataireId, String empreinte);

    @Modifying
    @Query(value = "DELETE FROM identite.defi_second_facteur WHERE locataire_id = :locataire AND empreinte = :empreinte",
            nativeQuery = true)
    int supprimer(@Param("locataire") UUID locataire, @Param("empreinte") String empreinte);
}
