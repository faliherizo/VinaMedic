package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.NoteJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Notes, en lecture ; l'insertion passe par le contexte de persistance, la révision par {@code NotesSql}. */
public interface NoteDepot extends Repository<NoteJpa, NoteJpa.Cle> {

    Optional<NoteJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<NoteJpa> findByLocataireIdAndInterventionIdOrderByCreeLeDescIdAsc(UUID locataireId, UUID interventionId, Limit limite);
}
