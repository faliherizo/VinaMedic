package ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.SuiviUsagerJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Suivis d'usager en lecture ; insertion par l'{@code EntityManager}, transfert par une requête conditionnelle. */
public interface SuiviUsagerDepot extends Repository<SuiviUsagerJpa, SuiviUsagerJpa.Cle> {

    Optional<SuiviUsagerJpa> findByLocataireIdAndPatientId(UUID locataireId, UUID patientId);

    List<SuiviUsagerJpa> findByLocataireIdAndPatientIdIn(UUID locataireId, Collection<UUID> patients);
}
