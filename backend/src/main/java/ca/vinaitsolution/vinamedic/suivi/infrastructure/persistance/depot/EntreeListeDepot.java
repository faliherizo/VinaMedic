package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.EntreeListeJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Entrées des listes en lecture ; insertion par l'{@code EntityManager}, modification par une requête conditionnelle. */
public interface EntreeListeDepot extends Repository<EntreeListeJpa, EntreeListeJpa.Cle> {

    Optional<EntreeListeJpa> findByLocataireIdAndListeIdAndPatientId(UUID locataireId, UUID listeId, UUID patientId);

    /** Au plus 500 entrées par liste (plafond tenu à l'écriture). */
    List<EntreeListeJpa> findFirst500ByLocataireIdAndListeIdOrderByCreeLeAscPatientIdAsc(UUID locataireId, UUID listeId);

    long countByLocataireIdAndListeId(UUID locataireId, UUID listeId);
}
