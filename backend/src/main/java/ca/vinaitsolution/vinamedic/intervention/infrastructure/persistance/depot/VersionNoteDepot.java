package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.VersionNoteJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Versions d'une note, en lecture (ajout seul) ; au plus 50. */
public interface VersionNoteDepot extends Repository<VersionNoteJpa, VersionNoteJpa.Cle> {

    List<VersionNoteJpa> findByLocataireIdAndNoteIdOrderByNoAsc(UUID locataireId, UUID noteId);
}
